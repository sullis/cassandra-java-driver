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
package com.datastax.dse.driver.api.core.data.geometry;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.testinfra.ccm.CcmExtension;
import com.datastax.oss.driver.api.testinfra.requirement.BackendRequirement;
import com.datastax.oss.driver.api.testinfra.requirement.BackendType;
import com.datastax.oss.driver.api.testinfra.session.SessionExtension;
import org.assertj.core.util.Lists;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.extension.RegisterExtension;

@BackendRequirement(type = BackendType.DSE, minInclusive = "5.0")
public class PointIT extends GeometryIT<Point> {

  @RegisterExtension
  @Order(1)
  private static CcmExtension ccm = CcmExtension.getInstance();

  @RegisterExtension
  @Order(2)
  private static SessionExtension<CqlSession> sessionExtension =
      SessionExtension.builder(ccm).build();

  private static final String POINT_TYPE = "PointType";

  public PointIT() {
    super(
        Lists.newArrayList(
            Point.fromCoordinates(-1.0, -5),
            Point.fromCoordinates(0, 0),
            Point.fromCoordinates(1.1, 2.2),
            Point.fromCoordinates(Double.MIN_VALUE, 0),
            Point.fromCoordinates(Double.MAX_VALUE, Double.MIN_VALUE)),
        Point.class,
        sessionExtension);
  }

  @BeforeAll
  public static void initialize() {
    onTestContextInitialized(POINT_TYPE, sessionExtension);
  }
}
