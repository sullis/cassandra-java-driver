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
package com.datastax.oss.driver.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.datastax.dse.driver.api.core.cql.reactive.ReactiveResultSet;
import com.datastax.dse.driver.api.core.cql.reactive.ReactiveRow;
import com.datastax.dse.driver.api.mapper.reactive.MappedReactiveResultSet;
import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.SimpleStatement;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.DaoKeyspace;
import com.datastax.oss.driver.api.mapper.annotations.DefaultNullSavingStrategy;
import com.datastax.oss.driver.api.mapper.annotations.Insert;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Select;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import com.datastax.oss.driver.api.testinfra.ccm.CcmExtension;
import com.datastax.oss.driver.api.testinfra.session.SessionExtension;
import io.reactivex.Flowable;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("ParallelizableTests")
public class InsertReactiveIT extends InventoryITBase {

  @RegisterExtension
  @Order(1)
  private static CcmExtension ccmExtension = CcmExtension.getInstance();

  @RegisterExtension
  @Order(2)
  private static SessionExtension<CqlSession> sessionExtension =
      SessionExtension.builder(ccmExtension).build();

  private static DseProductDao dao;

  @BeforeAll
  public static void setup() {
    CqlSession session = sessionExtension.session();

    for (String query : createStatements(ccmExtension)) {
      session.execute(
          SimpleStatement.builder(query)
              .setExecutionProfile(sessionExtension.slowProfile())
              .build());
    }

    DseInventoryMapper dseInventoryMapper =
        new InsertReactiveIT_DseInventoryMapperBuilder(session).build();
    dao = dseInventoryMapper.productDao(sessionExtension.keyspace());
  }

  @BeforeEach
  public void clearProductData() {
    CqlSession session = sessionExtension.session();
    session.execute(
        SimpleStatement.builder("TRUNCATE product")
            .setExecutionProfile(sessionExtension.slowProfile())
            .build());
  }

  @Test
  public void should_insert_entity_returning_reactive_result_set() {
    assertThat(
            Flowable.fromPublisher(dao.findByIdReactive(FLAMETHROWER.getId()))
                .singleElement()
                .blockingGet())
        .isNull();
    assertThat(Flowable.fromPublisher(dao.saveReactive(FLAMETHROWER)).singleElement().blockingGet())
        .isNull();
    assertThat(Flowable.fromPublisher(dao.findByIdReactive(FLAMETHROWER.getId())).blockingSingle())
        .isEqualTo(FLAMETHROWER);
  }

  @Test
  public void should_insert_entity_if_not_exists_reactive() {
    UUID id = FLAMETHROWER.getId();
    assertThat(Flowable.fromPublisher(dao.findByIdReactive(id)).singleElement().blockingGet())
        .isNull();
    {
      ReactiveResultSet rs = dao.saveIfNotExistsReactive(FLAMETHROWER);
      ReactiveRow row = Flowable.fromPublisher(rs).blockingSingle();
      assertThat(row.wasApplied()).isTrue();
      assertThat(Flowable.fromPublisher(rs.wasApplied()).blockingSingle()).isTrue();
    }
    assertThat(Flowable.fromPublisher(dao.findByIdReactive(id)).blockingSingle())
        .isNotNull()
        .isEqualTo(FLAMETHROWER);
    {
      ReactiveResultSet rs = dao.saveIfNotExistsReactive(FLAMETHROWER);
      ReactiveRow row = Flowable.fromPublisher(rs).singleElement().blockingGet();
      assertThat(row.wasApplied()).isFalse();
      assertThat(Flowable.fromPublisher(rs.wasApplied()).blockingSingle()).isFalse();
    }
  }

  @Mapper
  public interface DseInventoryMapper {

    @DaoFactory
    DseProductDao productDao(@DaoKeyspace CqlIdentifier keyspace);
  }

  @Dao
  @DefaultNullSavingStrategy(NullSavingStrategy.SET_TO_NULL)
  public interface DseProductDao {

    @Insert
    ReactiveResultSet saveReactive(Product product);

    @Insert(ifNotExists = true)
    ReactiveResultSet saveIfNotExistsReactive(Product product);

    @Select
    MappedReactiveResultSet<Product> findByIdReactive(UUID productId);
  }
}
