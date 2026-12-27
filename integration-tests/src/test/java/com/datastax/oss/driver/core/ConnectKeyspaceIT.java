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
package com.datastax.oss.driver.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.InvalidKeyspaceException;
import com.datastax.oss.driver.api.core.config.DefaultDriverOption;
import com.datastax.oss.driver.api.core.config.DriverConfigLoader;
import com.datastax.oss.driver.api.core.session.Session;
import com.datastax.oss.driver.api.testinfra.ccm.CcmExtension;
import com.datastax.oss.driver.api.testinfra.session.SessionExtension;
import com.datastax.oss.driver.api.testinfra.session.SessionUtils;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("ParallelizableTests")
public class ConnectKeyspaceIT {
  @RegisterExtension
  @Order(1)
  private static final CcmExtension CCM_EXTENSION = CcmExtension.getInstance();

  @RegisterExtension
  @Order(2)
  private static final SessionExtension<CqlSession> SESSION_EXTENSION =
      SessionExtension.builder(CCM_EXTENSION).build();

  @Test
  public void should_connect_to_existing_keyspace() {
    CqlIdentifier keyspace = SESSION_EXTENSION.keyspace();
    try (Session session = SessionUtils.newSession(CCM_EXTENSION, keyspace)) {
      assertThat(session.getKeyspace()).hasValue(keyspace);
    }
  }

  @Test
  public void should_connect_with_no_keyspace() {
    try (Session session = SessionUtils.newSession(CCM_EXTENSION)) {
      assertThat(session.getKeyspace()).isEmpty();
    }
  }

  @Test
  public void should_fail_to_connect_to_non_existent_keyspace_when_not_reconnecting_on_init() {
    assertThatThrownBy(() -> should_fail_to_connect_to_non_existent_keyspace(null))
        .isInstanceOf(InvalidKeyspaceException.class);
  }

  @Test
  public void should_fail_to_connect_to_non_existent_keyspace_when_reconnecting_on_init() {
    assertThatThrownBy(
            () ->
                // Just checking that we don't trigger retries for this unrecoverable error
                should_fail_to_connect_to_non_existent_keyspace(
                    SessionUtils.configLoaderBuilder()
                        .withBoolean(DefaultDriverOption.RECONNECT_ON_INIT, true)
                        .build()))
        .isInstanceOf(InvalidKeyspaceException.class);
  }

  private void should_fail_to_connect_to_non_existent_keyspace(DriverConfigLoader loader) {
    CqlIdentifier keyspace = CqlIdentifier.fromInternal("does not exist");
    SessionUtils.newSession(CCM_EXTENSION, keyspace, loader);
  }
}
