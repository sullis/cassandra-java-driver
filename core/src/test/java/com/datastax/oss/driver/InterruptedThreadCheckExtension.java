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
package com.datastax.oss.driver;

import static org.assertj.core.api.Assertions.fail;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Fails any test that leaves the current thread interrupted.
 *
 * <p>If a test interrupted the main thread silently, this can make later tests fail. Instead, we
 * fail the test and clear the interrupt status.
 *
 * <p>Registered for all core tests through {@code
 * META-INF/services/org.junit.jupiter.api.extension.Extension}, with extension auto-detection
 * enabled in the surefire configuration.
 */
public class InterruptedThreadCheckExtension implements AfterEachCallback {

  @Override
  public void afterEach(ExtensionContext context) {
    // Note: Thread.interrupted() also clears the flag, which is what we want.
    if (Thread.interrupted()) {
      fail(context.getDisplayName() + " interrupted the main thread");
    }
  }
}
