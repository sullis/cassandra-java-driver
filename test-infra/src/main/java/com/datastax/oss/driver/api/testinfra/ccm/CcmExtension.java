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
package com.datastax.oss.driver.api.testinfra.ccm;

import com.datastax.oss.driver.categories.ParallelizableTests;
import java.lang.reflect.Method;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A JUnit Jupiter extension that creates a globally shared single node CCM cluster that is only
 * shut down when the JVM exits.
 *
 * <pre>{@code
 * @Tag(ParallelizableTests.TAG)
 * class MyIT {
 *   @RegisterExtension @Order(1)
 *   static final CcmExtension CCM = CcmExtension.getInstance();
 *
 *   @RegisterExtension @Order(2)
 *   static final SessionExtension<CqlSession> SESSION = SessionExtension.builder(CCM).build();
 * }
 * }</pre>
 *
 * <p>Because the cluster is shared, test classes that use this extension must be tagged with
 * {@code @Tag("ParallelizableTests")}; others are skipped.
 *
 * <p>Note that this extension should be considered mutually exclusive with {@link
 * CustomCcmExtension}. Creating instances of both can create resource issues.
 */
public class CcmExtension extends BaseCcmExtension {

  private static final CcmExtension INSTANCE = new CcmExtension();

  private volatile boolean started = false;

  private CcmExtension() {
    super(configureCcmBridge(CcmBridge.builder()).build());
  }

  public static CcmBridge.Builder configureCcmBridge(CcmBridge.Builder builder) {
    Logger logger = LoggerFactory.getLogger(CcmExtension.class);
    // "ccmrule.bridgecustomizer" is the former name of the property, still honored for existing
    // builds
    String customizerClass =
        System.getProperty(
            "ccm.bridgecustomizer",
            System.getProperty(
                "ccmrule.bridgecustomizer",
                "com.datastax.oss.driver.api.testinfra.ccm.DefaultCcmBridgeBuilderCustomizer"));
    try {
      Class<?> clazz = Class.forName(customizerClass);
      Method method = clazz.getMethod("configureBuilder", CcmBridge.Builder.class);
      return (CcmBridge.Builder) method.invoke(null, builder);
    } catch (Exception e) {
      logger.warn(
          "Could not find CCM customizer {}, will use the default CcmBridge.", customizerClass, e);
      return builder;
    }
  }

  @Override
  protected synchronized void before() {
    if (!started) {
      // synchronize before so blocks on other before() call waiting to finish.
      super.before();
      started = true;
    }
  }

  @Override
  protected void after() {
    // override after so we don't remove when done.
  }

  @Override
  public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
    if (!context.getTags().contains(ParallelizableTests.TAG)) {
      return ConditionEvaluationResult.disabled(
          String.format(
              "Tests using %s must be annotated with `@Tag(\"%s\")`. Test: %s",
              CcmExtension.class.getSimpleName(), ParallelizableTests.TAG, context.getUniqueId()));
    }
    return super.evaluateExecutionCondition(context);
  }

  public static CcmExtension getInstance() {
    return INSTANCE;
  }
}
