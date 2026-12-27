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

import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.config.DriverConfigLoader;
import com.datastax.oss.driver.api.core.config.DriverExecutionProfile;
import com.datastax.oss.driver.api.core.metadata.NodeStateListener;
import com.datastax.oss.driver.api.core.metadata.schema.SchemaChangeListener;
import com.datastax.oss.driver.api.core.session.Session;
import com.datastax.oss.driver.api.testinfra.CassandraResource;
import com.datastax.oss.driver.api.testinfra.ExternalResourceExtension;

/**
 * A JUnit Jupiter extension that creates and manages a {@link Session} instance for a test.
 *
 * <p>Use it in conjunction with a {@link
 * com.datastax.oss.driver.api.testinfra.CassandraResourceExtension} that creates the server
 * resource to connect to, and use {@link org.junit.jupiter.api.Order @Order} so that the server is
 * set up first (and torn down last):
 *
 * <pre>{@code
 * @RegisterExtension @Order(1)
 * static final CcmExtension CCM = CcmExtension.getInstance();
 *
 * // Or: static final SimulacronExtension SIMULACRON =
 * //    new SimulacronExtension(ClusterSpec.builder().withNodes(3));
 *
 * @RegisterExtension @Order(2)
 * static final SessionExtension<CqlSession> SESSION = SessionExtension.builder(CCM).build();
 *
 * @Test
 * void should_do_something() {
 *   SESSION.session().execute("some query");
 * }
 * }</pre>
 *
 * Register it on a {@code static} field to share the session among all tests of the class, or on an
 * instance field to get a new session for each test.
 *
 * <p>Optionally, it can also create a dedicated keyspace (useful to isolate tests that share a
 * common server).
 *
 * <p>If you would rather create a new keyspace manually in each test, see the utility methods in
 * {@link SessionUtils}.
 */
public class SessionExtension<SessionT extends Session> extends ExternalResourceExtension {

  private final ManagedSession<SessionT> managedSession;

  /**
   * Returns a builder to construct an instance with a fluent API.
   *
   * @param cassandraResource resource to create sessions for.
   */
  public static CqlSessionExtensionBuilder builder(CassandraResource cassandraResource) {
    return new CqlSessionExtensionBuilder(cassandraResource);
  }

  /** @see #builder(CassandraResource) */
  public SessionExtension(
      CassandraResource cassandraResource,
      boolean createKeyspace,
      NodeStateListener nodeStateListener,
      SchemaChangeListener schemaChangeListener,
      DriverConfigLoader configLoader,
      String graphName,
      boolean isCoreGraph) {
    this.managedSession =
        new ManagedSession<>(
            cassandraResource,
            createKeyspace,
            nodeStateListener,
            schemaChangeListener,
            configLoader,
            graphName,
            isCoreGraph);
  }

  @Override
  protected void before() {
    managedSession.open();
  }

  @Override
  protected void after() {
    managedSession.close();
  }

  /** @return the session created by this extension. */
  public SessionT session() {
    return managedSession.session();
  }

  /**
   * @return the identifier of the keyspace associated with this extension, or {@code null} if no
   *     keyspace was created (this is always the case if the server resource is a {@link
   *     com.datastax.oss.driver.api.testinfra.simulacron.SimulacronExtension}).
   */
  public CqlIdentifier keyspace() {
    return managedSession.keyspace();
  }

  public String getGraphName() {
    return managedSession.getGraphName();
  }

  /** @return a config profile where the request timeout is 30 seconds. * */
  public DriverExecutionProfile slowProfile() {
    return managedSession.slowProfile();
  }
}
