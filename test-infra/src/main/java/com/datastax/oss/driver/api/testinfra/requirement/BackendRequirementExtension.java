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
package com.datastax.oss.driver.api.testinfra.requirement;

import com.datastax.oss.driver.api.core.Version;
import com.datastax.oss.driver.api.testinfra.ccm.CcmBridge;
import java.lang.reflect.AnnotatedElement;
import java.util.Collection;
import java.util.Optional;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * A JUnit Jupiter {@link ExecutionCondition} that disables test classes and test methods whose
 * {@link BackendRequirement} (or legacy {@link
 * com.datastax.oss.driver.api.testinfra.CassandraRequirement} / {@link
 * com.datastax.oss.driver.api.testinfra.DseRequirement}) annotations are not satisfied by the
 * configured backend.
 *
 * <p>The CCM extensions apply this condition automatically. Register it explicitly for tests that
 * do not use them:
 *
 * <pre>{@code
 * @ExtendWith(BackendRequirementExtension.class)
 * class MyTest { ... }
 * }</pre>
 *
 * <p>Unlike its JUnit 4 counterpart, which only saw the annotations of the element it was attached
 * to, this condition checks both test classes and individual test methods.
 */
public class BackendRequirementExtension implements ExecutionCondition {

  @Override
  public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
    return evaluate(context);
  }

  /** Evaluates the requirements of the class or method that {@code context} describes. */
  public static ConditionEvaluationResult evaluate(ExtensionContext context) {
    Optional<AnnotatedElement> element = context.getElement();
    if (!element.isPresent()) {
      return ConditionEvaluationResult.enabled("No annotated element");
    }
    Collection<VersionRequirement> requirements = VersionRequirement.fromAnnotations(element.get());
    BackendType backend = getBackendType();
    Version version = getVersion();
    if (VersionRequirement.meetsAny(requirements, backend, version)) {
      return ConditionEvaluationResult.enabled("Backend requirements met");
    }
    return ConditionEvaluationResult.disabled(
        VersionRequirement.buildReasonString(requirements, backend, version));
  }

  protected static BackendType getBackendType() {
    return CcmBridge.DISTRIBUTION;
  }

  protected static Version getVersion() {
    return CcmBridge.VERSION;
  }
}
