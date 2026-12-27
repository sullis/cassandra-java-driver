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

/**
 * A JUnit Jupiter extension that manages a {@link CassandraResource}.
 *
 * <p>Pair it with a {@link com.datastax.oss.driver.api.testinfra.session.SessionExtension} that
 * connects to it, and order them so that the server is started first:
 *
 * <pre>{@code
 * @RegisterExtension @Order(1)
 * static final CcmExtension CCM = CcmExtension.getInstance();
 *
 * @RegisterExtension @Order(2)
 * static final SessionExtension<CqlSession> SESSION = SessionExtension.builder(CCM).build();
 * }</pre>
 */
public abstract class CassandraResourceExtension extends ExternalResourceExtension
    implements CassandraResource {}
