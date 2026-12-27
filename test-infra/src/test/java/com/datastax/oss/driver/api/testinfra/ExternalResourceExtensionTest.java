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

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.platform.testkit.engine.EngineTestKit;

public class ExternalResourceExtensionTest {

  private static final List<String> EVENTS = new CopyOnWriteArrayList<>();

  @BeforeEach
  public void clearEvents() {
    EVENTS.clear();
  }

  @Test
  public void should_set_up_static_extension_once_per_class() {
    execute(StaticFixture.class);

    assertThat(EVENTS).containsExactly("before:static", "test", "test", "after:static");
  }

  @Test
  public void should_set_up_instance_extension_once_per_test() {
    execute(InstanceFixture.class);

    assertThat(EVENTS)
        .containsExactly(
            "before:instance",
            "test",
            "after:instance",
            "before:instance",
            "test",
            "after:instance");
  }

  @Test
  public void should_set_up_ordered_extensions_in_order_and_tear_down_in_reverse() {
    execute(OrderedFixture.class);

    assertThat(EVENTS)
        .containsExactly(
            "before:server", "before:session", "test", "after:session", "after:server");
  }

  @Test
  public void should_not_set_up_static_extension_again_for_nested_class() {
    execute(NestedFixture.class);

    assertThat(EVENTS).containsExactly("before:static", "test", "nested-test", "after:static");
  }

  private static void execute(Class<?> testClass) {
    EngineTestKit.engine("junit-jupiter")
        .selectors(selectClass(testClass))
        .execute()
        .testEvents()
        .assertStatistics(stats -> stats.failed(0).aborted(0));
  }

  static class RecordingExtension extends ExternalResourceExtension {
    private final String name;

    RecordingExtension(String name) {
      this.name = name;
    }

    @Override
    protected void before() {
      EVENTS.add("before:" + name);
    }

    @Override
    protected void after() {
      EVENTS.add("after:" + name);
    }
  }

  static class StaticFixture {
    @RegisterExtension static RecordingExtension resource = new RecordingExtension("static");

    @Test
    void test1() {
      EVENTS.add("test");
    }

    @Test
    void test2() {
      EVENTS.add("test");
    }
  }

  @org.junit.jupiter.api.TestMethodOrder(org.junit.jupiter.api.MethodOrderer.MethodName.class)
  static class InstanceFixture {
    @RegisterExtension RecordingExtension resource = new RecordingExtension("instance");

    @Test
    void test1() {
      EVENTS.add("test");
    }

    @Test
    void test2() {
      EVENTS.add("test");
    }
  }

  static class OrderedFixture {
    // declared in reverse order on purpose: @Order must win
    @RegisterExtension
    @Order(2)
    static RecordingExtension session = new RecordingExtension("session");

    @RegisterExtension
    @Order(1)
    static RecordingExtension server = new RecordingExtension("server");

    @Test
    void test() {
      EVENTS.add("test");
    }
  }

  static class NestedFixture {
    @RegisterExtension static RecordingExtension resource = new RecordingExtension("static");

    @Test
    void test() {
      EVENTS.add("test");
    }

    @Nested
    class Inner {
      @Test
      void test() {
        EVENTS.add("nested-test");
      }
    }
  }
}
