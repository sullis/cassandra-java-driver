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

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The bundles the OSGi tests provision.
 *
 * <p>Driver modules are installed from their {@code target/classes} directories, which must hold an
 * up-to-date OSGi manifest. Third-party bundles are installed from {@code target/osgi-bundles},
 * where the build copies them (see this module's pom).
 */
public class BundleOptions {

  private static final Path THIRD_PARTY_BUNDLES = Paths.get("target", "osgi-bundles");

  public static OsgiOption commonBundles() {
    return OsgiOption.of(
        setup ->
            setup
                .bundle(jar("java-driver-guava-shaded"))
                .bundle(jar("metrics-core"))
                .bundle(jar("slf4j-api"))
                .bundle(jar("HdrHistogram"))
                .bundle(jar("config"))
                .bundle(jar("native-protocol")),
        logbackBundles());
  }

  public static OsgiOption applicationBundle() {
    return setup ->
        setup
            .property("cassandra.contactpoints", "127.0.0.1")
            .property("cassandra.port", "9042")
            .property("cassandra.keyspace", "test_osgi")
            .applicationBundle(moduleClasses("osgi-tests"));
  }

  public static OsgiOption driverCoreBundle() {
    return setup -> setup.bundle(moduleClasses("core"));
  }

  public static OsgiOption driverCoreShadedBundle() {
    return setup -> setup.bundle(moduleClasses("core-shaded"));
  }

  public static OsgiOption driverQueryBuilderBundle() {
    return setup -> setup.bundle(moduleClasses("query-builder"));
  }

  public static OsgiOption driverMapperRuntimeBundle() {
    return setup -> setup.bundle(moduleClasses("mapper-runtime"));
  }

  public static OsgiOption driverTestInfraBundle() {
    return setup -> setup.bundle(moduleClasses("test-infra"));
  }

  public static OsgiOption testBundles() {
    return OsgiOption.of(
        driverTestInfraBundle(),
        setup ->
            setup
                .bundle(jar("commons-exec"))
                .bundle(jar("assertj-core"))
                // required by AssertJ
                .bundle(jar("byte-buddy"))
                .bundle(jar("awaitility"))
                .bundle(jar("hamcrest")));
  }

  public static OsgiOption nettyBundles() {
    return setup ->
        setup
            .bundle(jar("netty-handler"))
            .bundle(jar("netty-buffer"))
            .bundle(jar("netty-codec"))
            .bundle(jar("netty-common"))
            .bundle(jar("netty-transport"))
            .bundle(jar("netty-transport-native-unix-common"))
            .bundle(jar("netty-resolver"));
  }

  public static OsgiOption logbackBundles() {
    // Logback reads its configuration from the logback.configurationFile system property, which
    // the build sets for the test JVM, where the framework runs.
    return setup -> setup.bundle(jar("logback-classic")).bundle(jar("logback-core"));
  }

  public static OsgiOption jacksonBundles() {
    return setup ->
        setup
            .bundle(jar("jackson-databind"))
            .bundle(jar("jackson-core"))
            .bundle(jar("jackson-annotations"));
  }

  public static OsgiOption lz4Bundle() {
    return setup ->
        setup
            .bundle(jar("lz4-java"))
            // at.yawk.lz4 requires sun.misc package
            .bundle(jar("com.diffplug.osgi.extension.sun.misc"))
            .property("cassandra.compression", "LZ4");
  }

  public static OsgiOption snappyBundle() {
    return setup -> setup.bundle(jar("snappy-java")).property("cassandra.compression", "SNAPPY");
  }

  public static OsgiOption tinkerpopBundles() {
    return setup ->
        setup
            .wrappedBundle(
                jarPath("gremlin-core"),
                bnd(
                    "Bundle-SymbolicName",
                    "org.apache.tinkerpop.gremlin-core",
                    // avoid exporting 'org.apache.tinkerpop.gremlin.*' as other Tinkerpop jars have
                    // this root package as well
                    "Export-Package",
                    "org.apache.tinkerpop.gremlin.jsr223.*,"
                        + "org.apache.tinkerpop.gremlin.process.*,"
                        + "org.apache.tinkerpop.gremlin.structure.*,"
                        + "org.apache.tinkerpop.gremlin.util.*"))
            .wrappedBundle(
                jarPath("tinkergraph-gremlin"),
                bnd(
                    "Bundle-SymbolicName",
                    "org.apache.tinkerpop.tinkergraph-gremlin",
                    "Export-Package",
                    "org.apache.tinkerpop.gremlin.tinkergraph.*"))
            .wrappedBundle(
                jarPath("gremlin-shaded"),
                bnd(
                    "Bundle-SymbolicName",
                    "org.apache.tinkerpop.gremlin-shaded",
                    "Export-Package",
                    "org.apache.tinkerpop.shaded.*"))
            .bundle(jar("jakarta.activation"))
            .bundle(jar("mailapi"))
            .bundle(jar("commons-text"))
            .bundle(jar("commons-configuration2"))
            .wrappedBundle(
                jarPath("commons-logging"),
                bnd(
                    "Bundle-SymbolicName",
                    "org.apache.commons.commons-logging",
                    "Bundle-Version",
                    "1.1.1",
                    "Export-Package",
                    "org.apache.commons.logging.*"))
            .bundle(jar("commons-collections"))
            .bundle(jar("commons-lang3"))
            .bundle(jar("commons-lang"))
            .wrappedBundle(
                jarPath("javatuples"),
                bnd(
                    "Bundle-SymbolicName",
                    "org.javatuples",
                    "Bundle-Version",
                    "1.2",
                    "Export-Package",
                    "org.javatuples.*"))
            .property("cassandra.graph", "true")
            .property("cassandra.graph.name", "test_osgi_graph");
  }

  public static OsgiOption esriBundles() {
    return setup ->
        setup
            .wrappedBundle(
                jarPath("esri-geometry-api"),
                bnd(
                    "Bundle-SymbolicName",
                    "com.esri.core.geometry",
                    "Export-Package",
                    "com.esri.core.geometry.*",
                    "Import-Package",
                    "com.fasterxml.jackson.*,com.fasterxml.jackson.databind.*"))
            .bundle(jar("jackson-core"))
            .property("cassandra.geo", "true");
  }

  public static OsgiOption reactiveBundles() {
    return setup ->
        setup
            .bundle(jar("reactive-streams"))
            .bundle(jar("rxjava"))
            .property("cassandra.reactive", "true");
  }

  /** The location of a driver module's {@code target/classes} directory, installed in place. */
  private static String moduleClasses(String module) {
    Path classes = Paths.get("..", module, "target", "classes").toAbsolutePath().normalize();
    if (!Files.isDirectory(classes.resolve("META-INF"))) {
      throw new IllegalStateException(
          classes + " has no OSGi manifest: build the " + module + " module first");
    }
    return "reference:" + classes.toUri();
  }

  /** The location of a third-party bundle. */
  private static String jar(String artifactId) {
    return jarPath(artifactId).toUri().toString();
  }

  private static Path jarPath(String artifactId) {
    Path jar = THIRD_PARTY_BUNDLES.resolve(artifactId + ".jar").toAbsolutePath();
    if (!Files.isRegularFile(jar)) {
      throw new IllegalStateException(
          jar + " is missing: it is copied by the build of this module, before the tests");
    }
    return jar;
  }

  private static Map<String, String> bnd(String... keysAndValues) {
    Map<String, String> instructions = new LinkedHashMap<>();
    for (int i = 0; i < keysAndValues.length; i += 2) {
      instructions.put(keysAndValues[i], keysAndValues[i + 1]);
    }
    return instructions;
  }
}
