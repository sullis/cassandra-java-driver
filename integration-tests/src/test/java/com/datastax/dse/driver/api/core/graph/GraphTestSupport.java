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
package com.datastax.dse.driver.api.core.graph;

import com.datastax.dse.driver.internal.core.graph.GraphProtocol;
import com.datastax.oss.driver.api.testinfra.ccm.CustomCcmExtension;
import com.datastax.oss.driver.api.testinfra.session.CqlSessionExtensionBuilder;

/** Utility for creating commonly used extension builders for tests. */
public class GraphTestSupport {

  /** CCM extension builder for Graph Data Type tests. */
  public static final CustomCcmExtension.Builder CCM_BUILDER_WITH_GRAPH =
      CustomCcmExtension.builder()
          .withDseWorkloads("graph")
          .withDseConfiguration("graph.max_query_params", 32)
          .withDseConfiguration(
              "graph.gremlin_server.scriptEngines.gremlin-groovy.config.sandbox_enabled", "false");

  /** CCM extension builder for general Graph workload tests. */
  public static final CustomCcmExtension.Builder GRAPH_CCM_EXTENSION_BUILDER =
      CustomCcmExtension.builder().withDseWorkloads("graph");

  /**
   * Creates a session extension builder for Classic Graph workloads with the default Graph
   * protocol. The default GraphProtocol for Classic Graph: GraphSON 2.0.
   *
   * @param ccmExtension CustomCcmExtension configured for Graph workloads
   * @return A session extension builder configured for Classic Graph workloads
   */
  public static CqlSessionExtensionBuilder getClassicGraphSessionBuilder(
      CustomCcmExtension ccmExtension) {
    return new CqlSessionExtensionBuilder(ccmExtension)
        .withCreateGraph()
        .withGraphProtocol(GraphProtocol.GRAPHSON_2_0.toInternalCode());
  }

  /**
   * Creates a session extension builder for Core Graph workloads with the default Graph protocol.
   * The default GraphProtocol for Core Graph: Graph Binary 1.0.
   *
   * @param ccmExtension CustomCcmExtension configured for Graph workloads
   * @return A session extension builder configured for Core Graph workloads
   */
  public static CqlSessionExtensionBuilder getCoreGraphSessionBuilder(
      CustomCcmExtension ccmExtension) {
    return new CqlSessionExtensionBuilder(ccmExtension)
        .withCreateGraph()
        .withCoreEngine()
        .withGraphProtocol(GraphProtocol.GRAPH_BINARY_1_0.toInternalCode());
  }
}
