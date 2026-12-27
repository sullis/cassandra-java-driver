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

import java.io.Serializable;

/**
 * A check of the application's {@code MailboxService}, given as a method reference to a public
 * static method of a class in the {@code checks} package, for example {@code
 * DefaultServiceChecks::checkService}.
 *
 * <p>It is serializable because {@link OsgiContainerExtension#runCheck(ServiceCheck)} reads which
 * method it refers to, and calls that method from the classes of the OSGi bundles.
 */
@FunctionalInterface
public interface ServiceCheck<ServiceT> extends Serializable {

  void check(ServiceT service) throws Exception;
}
