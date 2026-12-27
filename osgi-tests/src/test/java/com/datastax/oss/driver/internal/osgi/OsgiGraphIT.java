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
package com.datastax.oss.driver.internal.osgi;

import com.datastax.oss.driver.api.testinfra.requirement.BackendRequirement;
import com.datastax.oss.driver.api.testinfra.requirement.BackendType;
import com.datastax.oss.driver.internal.osgi.checks.DefaultServiceChecks;
import com.datastax.oss.driver.internal.osgi.checks.GraphServiceChecks;
import com.datastax.oss.driver.internal.osgi.support.BundleOptions;
import com.datastax.oss.driver.internal.osgi.support.OsgiCcmExtension;
import com.datastax.oss.driver.internal.osgi.support.OsgiContainerExtension;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@BackendRequirement(
    type = BackendType.DSE,
    minInclusive = "6.8",
    description = "Requires Core Graph")
public class OsgiGraphIT {

  @RegisterExtension
  @Order(1)
  static final OsgiCcmExtension CCM_EXTENSION = OsgiCcmExtension.getInstance();

  @RegisterExtension
  @Order(2)
  static final OsgiContainerExtension OSGI =
      OsgiContainerExtension.withOptions(
          BundleOptions.applicationBundle(),
          BundleOptions.driverCoreBundle(),
          BundleOptions.driverQueryBuilderBundle(),
          BundleOptions.driverMapperRuntimeBundle(),
          BundleOptions.commonBundles(),
          BundleOptions.nettyBundles(),
          BundleOptions.jacksonBundles(),
          BundleOptions.tinkerpopBundles(),
          BundleOptions.testBundles());

  @Test
  public void test_graph() throws Exception {
    OSGI.runCheck(DefaultServiceChecks::checkService);
    OSGI.runCheck(GraphServiceChecks::checkGraphService);
  }
}
