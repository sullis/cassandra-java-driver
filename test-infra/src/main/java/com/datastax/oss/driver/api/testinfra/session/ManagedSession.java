/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.datastax.oss.driver.api.testinfra.session;

import com.datastax.dse.driver.api.core.graph.ScriptGraphStatement;
import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.Version;
import com.datastax.oss.driver.api.core.config.DriverConfigLoader;
import com.datastax.oss.driver.api.core.config.DriverExecutionProfile;
import com.datastax.oss.driver.api.core.cql.SimpleStatement;
import com.datastax.oss.driver.api.core.cql.Statement;
import com.datastax.oss.driver.api.core.metadata.NodeStateListener;
import com.datastax.oss.driver.api.core.metadata.schema.SchemaChangeListener;
import com.datastax.oss.driver.api.core.session.Session;
import com.datastax.oss.driver.api.testinfra.CassandraResource;
import com.datastax.oss.driver.api.testinfra.ccm.CcmBridge;
import com.datastax.oss.driver.api.testinfra.ccm.SchemaChangeSynchronizer;
import com.datastax.oss.driver.api.testinfra.requirement.BackendType;
import java.util.Objects;

/**
 * The lifecycle of a test session (and its optional keyspace and graph), managed by {@link
 * SessionExtension}.
 */
final class ManagedSession<SessionT extends Session> {

  private static final Version V6_8_0 = Objects.requireNonNull(Version.parse("6.8.0"));

  // the CCM or Simulacron resource to depend on
  private final CassandraResource cassandraResource;
  private final NodeStateListener nodeStateListener;
  private final SchemaChangeListener schemaChangeListener;
  private final CqlIdentifier keyspace;
  private final DriverConfigLoader configLoader;
  private final String graphName;
  private final boolean isCoreGraph;

  // the session that is auto created and is tied to the given keyspace.
  private SessionT session;

  private DriverExecutionProfile slowProfile;

  ManagedSession(
      CassandraResource cassandraResource,
      boolean createKeyspace,
      NodeStateListener nodeStateListener,
      SchemaChangeListener schemaChangeListener,
      DriverConfigLoader configLoader,
      String graphName,
      boolean isCoreGraph) {
    this.cassandraResource = cassandraResource;
    this.nodeStateListener = nodeStateListener;
    this.schemaChangeListener = schemaChangeListener;
    this.keyspace =
        (cassandraResource.isSimulacron() || !createKeyspace)
            ? null
            : SessionUtils.uniqueKeyspaceId();
    this.configLoader = configLoader;
    this.graphName = graphName;
    this.isCoreGraph = isCoreGraph;
  }

  void open() {
    session =
        SessionUtils.newSession(
            cassandraResource, null, nodeStateListener, schemaChangeListener, null, configLoader);
    slowProfile = SessionUtils.slowProfile(session);
    if (keyspace != null) {
      SessionUtils.createKeyspace(session, keyspace, slowProfile);
      session.execute(
          SimpleStatement.newInstance(String.format("USE %s", keyspace.asCql(false))),
          Statement.SYNC);
    }
    if (graphName != null) {
      if (cassandraResource.isSimulacron() || !CcmBridge.isDistributionOf(BackendType.DSE)) {
        throw new IllegalArgumentException("DSE sessions require a DSE backend.");
      }
      if (CcmBridge.getDistributionVersion().compareTo(V6_8_0) >= 0) {
        session.execute(
            ScriptGraphStatement.newInstance(
                    String.format(
                        "system.graph('%s').ifNotExists()%s.create()",
                        this.graphName, isCoreGraph ? ".coreEngine()" : ".classicEngine()"))
                .setSystemQuery(true),
            ScriptGraphStatement.SYNC);
      } else {
        if (isCoreGraph) {
          throw new IllegalArgumentException(
              "Core graph is not supported for DSE version < " + V6_8_0);
        }
        session.execute(
            ScriptGraphStatement.newInstance(
                    String.format("system.graph('%s').ifNotExists().create()", this.graphName))
                .setSystemQuery(true),
            ScriptGraphStatement.SYNC);
      }
    }
  }

  void close() {
    if (graphName != null) {
      session.execute(
          ScriptGraphStatement.newInstance(
                  String.format("system.graph('%s').drop()", this.graphName))
              .setSystemQuery(true),
          ScriptGraphStatement.SYNC);
    }
    if (keyspace != null) {
      SchemaChangeSynchronizer.withLock(
          () -> {
            SessionUtils.dropKeyspace(session, keyspace, slowProfile);
          });
    }
    session.close();
  }

  SessionT session() {
    return session;
  }

  CqlIdentifier keyspace() {
    return keyspace;
  }

  String getGraphName() {
    return graphName;
  }

  DriverExecutionProfile slowProfile() {
    return slowProfile;
  }
}
