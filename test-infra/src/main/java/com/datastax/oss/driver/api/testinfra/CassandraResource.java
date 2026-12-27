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
package com.datastax.oss.driver.api.testinfra;

import com.datastax.oss.driver.api.core.ProtocolVersion;
import com.datastax.oss.driver.api.core.metadata.EndPoint;
import com.datastax.oss.driver.internal.core.metadata.DefaultEndPoint;
import java.net.InetSocketAddress;
import java.util.Collections;
import java.util.Set;

/**
 * A Cassandra server resource (a CCM cluster or a Simulacron cluster) that sessions can connect to.
 *
 * <p>This abstraction is independent of any test framework; see {@link CassandraResourceExtension}
 * for the JUnit Jupiter implementation.
 */
public interface CassandraResource {

  /**
   * @return Default contact points associated with this cassandra resource. By default returns
   *     127.0.0.1
   */
  default Set<EndPoint> getContactPoints() {
    return Collections.singleton(new DefaultEndPoint(new InetSocketAddress("127.0.0.1", 9042)));
  }

  /** @return The highest protocol version supported by this resource. */
  ProtocolVersion getHighestProtocolVersion();

  /**
   * @return whether this resource is a Simulacron cluster (as opposed to a real Cassandra cluster).
   *     Some operations, like creating a keyspace, are skipped for simulated clusters.
   */
  default boolean isSimulacron() {
    return false;
  }
}
