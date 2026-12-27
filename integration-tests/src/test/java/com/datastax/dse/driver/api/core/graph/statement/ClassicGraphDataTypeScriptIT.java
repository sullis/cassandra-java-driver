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
package com.datastax.dse.driver.api.core.graph.statement;

import com.datastax.dse.driver.api.core.graph.ClassicGraphDataTypeITBase;
import com.datastax.dse.driver.api.core.graph.GraphTestSupport;
import com.datastax.dse.driver.api.core.graph.SampleGraphScripts;
import com.datastax.dse.driver.api.core.graph.ScriptGraphStatement;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.testinfra.ccm.CustomCcmExtension;
import com.datastax.oss.driver.api.testinfra.requirement.BackendRequirement;
import com.datastax.oss.driver.api.testinfra.requirement.BackendType;
import com.datastax.oss.driver.api.testinfra.session.SessionExtension;
import org.apache.tinkerpop.gremlin.structure.Vertex;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.extension.RegisterExtension;

@BackendRequirement(
    type = BackendType.DSE,
    minInclusive = "5.0.4",
    description = "DSE 5.0.4 required for script API with GraphSON 2")
public class ClassicGraphDataTypeScriptIT extends ClassicGraphDataTypeITBase {

  @RegisterExtension
  @Order(1)
  private static final CustomCcmExtension CCM_EXTENSION =
      GraphTestSupport.CCM_BUILDER_WITH_GRAPH.build();

  @RegisterExtension
  @Order(2)
  private static final SessionExtension<CqlSession> SESSION_EXTENSION =
      GraphTestSupport.getClassicGraphSessionBuilder(CCM_EXTENSION).build();

  @BeforeAll
  public static void setupSchema() {
    SESSION_EXTENSION
        .session()
        .execute(ScriptGraphStatement.newInstance(SampleGraphScripts.ALLOW_SCANS));
    SESSION_EXTENSION
        .session()
        .execute(ScriptGraphStatement.newInstance(SampleGraphScripts.MAKE_STRICT));
  }

  @Override
  public CqlSession session() {
    return SESSION_EXTENSION.session();
  }

  @Override
  public Vertex insertVertexAndReturn(String vertexLabel, String propertyName, Object value) {
    return SESSION_EXTENSION
        .session()
        .execute(
            ScriptGraphStatement.builder("g.addV(labelP).property(nameP, valueP)")
                .setQueryParam("labelP", vertexLabel)
                .setQueryParam("nameP", propertyName)
                .setQueryParam("valueP", value)
                .build())
        .one()
        .asVertex();
  }
}
