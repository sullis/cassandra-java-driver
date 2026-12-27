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
package com.datastax.dse.driver.internal.core.type.codec.geometry;

import com.datastax.dse.driver.api.core.data.geometry.Point;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

public class PointCodecTest extends GeometryCodecTest<Point, PointCodec> {

  public PointCodecTest() {
    super(new PointCodec());
  }

  public static Object[][] serde() {
    return new Object[][] {
      {null, null},
      {Point.fromCoordinates(1, 2), Point.fromCoordinates(1, 2)},
      {Point.fromCoordinates(-1.1, -2.2), Point.fromCoordinates(-1.1, -2.2)}
    };
  }

  public static Object[][] format() {
    return new Object[][] {
      {null, "NULL"},
      {Point.fromCoordinates(1, 2), "'POINT (1 2)'"},
      {Point.fromCoordinates(-1.1, -2.2), "'POINT (-1.1 -2.2)'"}
    };
  }

  public static Object[][] parse() {
    return new Object[][] {
      {null, null},
      {"", null},
      {" ", null},
      {"NULL", null},
      {" NULL ", null},
      {"'POINT ( 1 2 )'", Point.fromCoordinates(1, 2)},
      {"'POINT ( 1.0 2.0 )'", Point.fromCoordinates(1, 2)},
      {"' point ( -1.1 -2.2 )'", Point.fromCoordinates(-1.1, -2.2)},
      {" ' Point ( -1.1 -2.2 ) ' ", Point.fromCoordinates(-1.1, -2.2)}
    };
  }

  @ParameterizedTest
  @MethodSource("format")
  @Override
  public void should_format(Point input, String expected) {
    super.should_format(input, expected);
  }

  @ParameterizedTest
  @MethodSource("parse")
  @Override
  public void should_parse(String input, Point expected) {
    super.should_parse(input, expected);
  }
}
