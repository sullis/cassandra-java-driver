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

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.config.DriverConfigLoader;
import com.datastax.oss.driver.api.core.metadata.NodeStateListener;
import com.datastax.oss.driver.api.core.metadata.schema.SchemaChangeListener;
import com.datastax.oss.driver.api.testinfra.CassandraResource;

/** Builds a {@link SessionExtension} for a {@link CqlSession}. */
public class CqlSessionExtensionBuilder {

  private final CassandraResource cassandraResource;
  private boolean createKeyspace = true;
  private NodeStateListener nodeStateListener;
  private SchemaChangeListener schemaChangeListener;
  private DriverConfigLoader loader;
  private boolean createGraph;
  private boolean isCoreGraph;
  private String graphProtocol;

  public CqlSessionExtensionBuilder(CassandraResource cassandraResource) {
    this.cassandraResource = cassandraResource;
  }

  /**
   * Whether to create a keyspace.
   *
   * <p>If this is set, the extension will create a keyspace with a name unique to this test (this
   * allows multiple tests to run concurrently against the same server resource), and make the name
   * available through {@link SessionExtension#keyspace()}. The created session will be connected to
   * this keyspace.
   *
   * <p>If this method is not called, the default value is {@code true}.
   *
   * <p>Note that this option is only valid with a CCM resource. If the server resource is a
   * Simulacron cluster, this option is ignored, no keyspace gets created, and {@link
   * SessionExtension#keyspace()} returns {@code null}.
   */
  public CqlSessionExtensionBuilder withKeyspace(boolean createKeyspace) {
    this.createKeyspace = createKeyspace;
    return this;
  }

  /** A set of options to override in the session configuration. */
  public CqlSessionExtensionBuilder withConfigLoader(DriverConfigLoader loader) {
    this.loader = loader;
    return this;
  }

  public CqlSessionExtensionBuilder withNodeStateListener(NodeStateListener listener) {
    this.nodeStateListener = listener;
    return this;
  }

  public CqlSessionExtensionBuilder withSchemaChangeListener(SchemaChangeListener listener) {
    this.schemaChangeListener = listener;
    return this;
  }

  /**
   * Configures the extension to create a new graph instance.
   *
   * <p>This assumes that the associated {@link CassandraResource} is a DSE instance with the graph
   * workload enabled.
   *
   * <p>The name of the graph will be injected in the session's configuration, so that all graph
   * statements are automatically routed to it. It's also exposed via {@link
   * SessionExtension#getGraphName()}.
   */
  public CqlSessionExtensionBuilder withCreateGraph() {
    this.createGraph = true;
    return this;
  }

  public CqlSessionExtensionBuilder withCoreEngine() {
    this.isCoreGraph = true;
    return this;
  }

  public CqlSessionExtensionBuilder withGraphProtocol(String graphProtocol) {
    this.graphProtocol = graphProtocol;
    return this;
  }

  public SessionExtension<CqlSession> build() {
    String graphName = createGraph ? SessionConfigs.newGraphName() : null;
    return new SessionExtension<>(
        cassandraResource,
        createKeyspace,
        nodeStateListener,
        schemaChangeListener,
        SessionConfigs.buildLoader(loader, graphName, graphProtocol),
        graphName,
        isCoreGraph);
  }
}
