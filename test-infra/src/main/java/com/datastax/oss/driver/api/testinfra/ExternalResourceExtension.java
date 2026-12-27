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

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;

/**
 * Base class for JUnit Jupiter extensions that manage an external resource with a {@link #before()}
 * / {@link #after()} lifecycle.
 *
 * <p>Register it with {@link org.junit.jupiter.api.extension.RegisterExtension @RegisterExtension}:
 *
 * <ul>
 *   <li>on a {@code static} field, the resource is set up once before all tests of the class, and
 *       torn down after all of them;
 *   <li>on an instance field, the resource is set up before each test, and torn down after it.
 * </ul>
 *
 * When several resources depend on each other (for example a session that connects to a cluster),
 * use {@link org.junit.jupiter.api.Order @Order} on the fields so that the dependency is set up
 * first; JUnit tears extensions down in the reverse order.
 */
public abstract class ExternalResourceExtension
    implements BeforeAllCallback, AfterAllCallback, BeforeEachCallback, AfterEachCallback {

  private static final Namespace NAMESPACE = Namespace.create(ExternalResourceExtension.class);

  /** Sets up the resource. */
  protected abstract void before();

  /** Tears down the resource. */
  protected abstract void after();

  @Override
  public void beforeAll(ExtensionContext context) {
    // A static extension is also visible to @Nested classes: only set it up once, for the
    // outermost class.
    if (context.getStore(NAMESPACE).get(this) == null) {
      before();
      context.getStore(NAMESPACE).put(this, context.getUniqueId());
    }
  }

  @Override
  public void afterAll(ExtensionContext context) {
    if (context.getUniqueId().equals(context.getStore(NAMESPACE).get(this))) {
      after();
    }
  }

  @Override
  public void beforeEach(ExtensionContext context) {
    // Store lookups fall back to the parent (class) context: if the resource was set up at the
    // class level, there is nothing to do.
    if (context.getStore(NAMESPACE).get(this) == null) {
      before();
      context.getStore(NAMESPACE).put(this, context.getUniqueId());
    }
  }

  @Override
  public void afterEach(ExtensionContext context) {
    if (context.getUniqueId().equals(context.getStore(NAMESPACE).get(this))) {
      after();
    }
  }
}
