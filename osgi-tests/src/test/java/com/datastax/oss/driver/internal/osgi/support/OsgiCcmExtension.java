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
package com.datastax.oss.driver.internal.osgi.support;

import com.datastax.oss.driver.api.core.Version;
import com.datastax.oss.driver.api.testinfra.ccm.BaseCcmExtension;
import com.datastax.oss.driver.api.testinfra.ccm.CcmBridge;
import com.datastax.oss.driver.api.testinfra.requirement.BackendType;
import java.util.Objects;
import net.jcip.annotations.GuardedBy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The single-node CCM cluster shared by all the OSGi tests: it is created by the first test class
 * that needs it, and removed when the JVM exits.
 *
 * <p>Like any {@link BaseCcmExtension}, it also skips test classes whose {@code
 * BackendRequirement}s are not met.
 */
public class OsgiCcmExtension extends BaseCcmExtension {

  private static final Logger LOGGER = LoggerFactory.getLogger(OsgiCcmExtension.class);

  private static final Version DSE_5_0 = Objects.requireNonNull(Version.parse("5.0"));

  private static final OsgiCcmExtension INSTANCE = new OsgiCcmExtension();

  public static OsgiCcmExtension getInstance() {
    return INSTANCE;
  }

  @GuardedBy("this")
  private boolean started = false;

  private OsgiCcmExtension() {
    super(configure(CcmBridge.builder().withNodes(1)).build());
  }

  private static CcmBridge.Builder configure(CcmBridge.Builder builder) {
    if (CcmBridge.isDistributionOf(BackendType.DSE, (dist, cass) -> dist.compareTo(DSE_5_0) >= 0)) {
      builder.withDseWorkloads("graph");
    }
    return builder;
  }

  @Override
  protected synchronized void before() {
    if (!started) {
      LOGGER.info(
          "Starting CCM, running {} version {}",
          CcmBridge.DISTRIBUTION,
          CcmBridge.getDistributionVersion());
      super.before();
      started = true;
      LOGGER.info("CCM started");
    }
  }

  @Override
  protected void after() {
    // keep the cluster for the next test classes: BaseCcmExtension removes it when the JVM exits
  }
}
