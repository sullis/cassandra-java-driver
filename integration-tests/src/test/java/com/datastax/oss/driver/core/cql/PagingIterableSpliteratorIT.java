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
package com.datastax.oss.driver.core.cql;

import static org.assertj.core.api.Assertions.assertThat;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.config.DefaultDriverOption;
import com.datastax.oss.driver.api.core.config.DriverExecutionProfile;
import com.datastax.oss.driver.api.core.cql.BatchStatement;
import com.datastax.oss.driver.api.core.cql.BatchStatementBuilder;
import com.datastax.oss.driver.api.core.cql.DefaultBatchType;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.core.cql.SimpleStatement;
import com.datastax.oss.driver.api.testinfra.ccm.CcmExtension;
import com.datastax.oss.driver.api.testinfra.session.SessionExtension;
import java.util.Spliterator;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("ParallelizableTests")
public class PagingIterableSpliteratorIT {

  @RegisterExtension
  @Order(1)
  private static final CcmExtension CCM_EXTENSION = CcmExtension.getInstance();

  @RegisterExtension
  @Order(2)
  private static final SessionExtension<CqlSession> SESSION_EXTENSION =
      SessionExtension.builder(CCM_EXTENSION).build();

  @BeforeAll
  public static void setupSchema() {
    SESSION_EXTENSION
        .session()
        .execute(
            SimpleStatement.builder(
                    "CREATE TABLE IF NOT EXISTS test (k0 int, k1 int, v int, PRIMARY KEY(k0, k1))")
                .setExecutionProfile(SESSION_EXTENSION.slowProfile())
                .build());
    PreparedStatement prepared =
        SESSION_EXTENSION.session().prepare("INSERT INTO test (k0, k1, v) VALUES (?, ?, ?)");
    for (int i = 0; i < 20_000; i += 1_000) {
      BatchStatementBuilder batch = BatchStatement.builder(DefaultBatchType.UNLOGGED);
      for (int j = 0; j < 1_000; j++) {
        int n = i + j;
        batch.addStatement(prepared.bind(0, n, n));
      }
      SESSION_EXTENSION
          .session()
          .execute(batch.setExecutionProfile(SESSION_EXTENSION.slowProfile()).build());
    }
  }

  @ParameterizedTest
  @MethodSource("pageSizes")
  public void should_consume_spliterator(int pageSize, boolean parallel) throws Exception {
    CqlSession session = SESSION_EXTENSION.session();
    DriverExecutionProfile profile =
        session
            .getContext()
            .getConfig()
            .getDefaultProfile()
            .withInt(DefaultDriverOption.REQUEST_PAGE_SIZE, pageSize);
    ResultSet result =
        session.execute(
            SimpleStatement.newInstance("SELECT v FROM test where k0 = 0")
                .setExecutionProfile(profile));
    Spliterator<Row> spliterator = result.spliterator();
    if (pageSize > 20_000) {
      // if the page size is greater than the result set size,
      // we create a SinglePageResultSet with known spliterator size
      assertThat(spliterator.estimateSize()).isEqualTo(20_000);
      assertThat(spliterator.getExactSizeIfKnown()).isEqualTo(20_000);
      assertThat(spliterator.characteristics())
          .isEqualTo(
              Spliterator.ORDERED
                  | Spliterator.IMMUTABLE
                  | Spliterator.NONNULL
                  | Spliterator.SIZED
                  | Spliterator.SUBSIZED);
    } else {
      assertThat(spliterator.estimateSize()).isEqualTo(Long.MAX_VALUE);
      assertThat(spliterator.getExactSizeIfKnown()).isEqualTo(-1);
      assertThat(spliterator.characteristics())
          .isEqualTo(Spliterator.ORDERED | Spliterator.IMMUTABLE | Spliterator.NONNULL);
    }
    long count = StreamSupport.stream(spliterator, parallel).count();
    assertThat(count).isEqualTo(20_000L);
  }

  public static Object[][] pageSizes() {
    return new Object[][] {
      {30_000, false},
      {20_000, false},
      {10_000, false},
      {5_000, false},
      {500, false},
      {9_999, false},
      {10_001, false},
      {5, false},
      {19_995, false},
      {30_000, true},
      {20_000, true},
      {10_000, true},
      {5_000, true},
      {500, true},
      {9_999, true},
      {10_001, true},
      {5, true},
      {19_995, true},
    };
  }
}
