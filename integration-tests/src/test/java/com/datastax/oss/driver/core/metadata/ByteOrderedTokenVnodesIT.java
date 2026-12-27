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
package com.datastax.oss.driver.core.metadata;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.config.DefaultDriverOption;
import com.datastax.oss.driver.api.testinfra.ccm.CustomCcmExtension;
import com.datastax.oss.driver.api.testinfra.requirement.BackendRequirement;
import com.datastax.oss.driver.api.testinfra.requirement.BackendType;
import com.datastax.oss.driver.api.testinfra.session.SessionExtension;
import com.datastax.oss.driver.api.testinfra.session.SessionUtils;
import com.datastax.oss.driver.internal.core.metadata.token.ByteOrderedToken;
import java.time.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.extension.RegisterExtension;

@BackendRequirement(
    type = BackendType.CASSANDRA,
    maxExclusive = "4.0-beta4",
    description =
        "Token allocation is not compatible with this partitioner, "
            + "but is enabled by default in C* 4.0 (see CASSANDRA-7032 and CASSANDRA-13701)")
public class ByteOrderedTokenVnodesIT extends TokenITBase {

  @RegisterExtension
  @Order(1)
  private static final CustomCcmExtension CCM_EXTENSION =
      CustomCcmExtension.builder()
          .withNodes(3)
          .withCreateOption("-p ByteOrderedPartitioner")
          .withCreateOption("--vnodes")
          .withCassandraConfiguration("range_request_timeout_in_ms", 45_000)
          .withCassandraConfiguration("read_request_timeout_in_ms", 45_000)
          .withCassandraConfiguration("write_request_timeout_in_ms", 45_000)
          .withCassandraConfiguration("request_timeout_in_ms", 45_000)
          .build();

  @RegisterExtension
  @Order(2)
  private static final SessionExtension<CqlSession> SESSION_EXTENSION =
      SessionExtension.builder(CCM_EXTENSION)
          .withKeyspace(false)
          .withConfigLoader(
              SessionUtils.configLoaderBuilder()
                  .withDuration(DefaultDriverOption.REQUEST_TIMEOUT, Duration.ofSeconds(30))
                  .build())
          .build();

  public ByteOrderedTokenVnodesIT() {
    super("org.apache.cassandra.dht.ByteOrderedPartitioner", ByteOrderedToken.class, true);
  }

  @Override
  protected CqlSession session() {
    return SESSION_EXTENSION.session();
  }

  @BeforeAll
  public static void createSchema() {
    TokenITBase.createSchema(SESSION_EXTENSION.session());
  }
}
