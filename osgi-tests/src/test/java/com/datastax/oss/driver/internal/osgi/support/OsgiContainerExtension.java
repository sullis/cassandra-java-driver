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

import static org.assertj.core.api.Assertions.fail;

import aQute.bnd.osgi.Analyzer;
import com.datastax.oss.driver.api.osgi.service.MailboxService;
import com.datastax.oss.driver.api.testinfra.ExternalResourceExtension;
import com.datastax.oss.driver.internal.osgi.checks.DefaultServiceChecks;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.invoke.MethodHandleInfo;
import java.lang.invoke.MethodType;
import java.lang.invoke.SerializedLambda;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.BundleException;
import org.osgi.framework.Constants;
import org.osgi.framework.FrameworkEvent;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.launch.Framework;
import org.osgi.framework.launch.FrameworkFactory;

/**
 * Runs an embedded OSGi framework (Apache Felix) for a test class, provisioned with the bundles of
 * the given {@link OsgiOption}s. Register it on a static field with {@code @RegisterExtension},
 * after the CCM extension (the application bundle connects to the cluster when it starts).
 *
 * <p>Tests then exercise the application's {@link MailboxService} with {@link
 * #runCheck(ServiceCheck)}. Checks run inside the framework, against the classes of the provisioned
 * bundles: the classes of the {@code checks} package are installed as a bundle of their own, which
 * imports whatever it needs dynamically.
 */
public class OsgiContainerExtension extends ExternalResourceExtension {

  private static final String CHECKS_PACKAGE = DefaultServiceChecks.class.getPackage().getName();
  private static final long STOP_TIMEOUT_MILLIS = 30_000;

  /** Creates an extension that provisions the framework with the given options. */
  public static OsgiContainerExtension withOptions(OsgiOption... options) {
    Setup setup = new Setup();
    for (OsgiOption option : options) {
      option.applyTo(setup);
    }
    return new OsgiContainerExtension(setup);
  }

  private final Setup setup;
  private Path storage;
  private Framework framework;
  private Bundle checksBundle;
  private Object service;

  private OsgiContainerExtension(Setup setup) {
    this.setup = setup;
  }

  @Override
  protected void before() {
    try {
      storage = Files.createTempDirectory(Paths.get("target"), "osgi-");
      Map<String, String> configuration = new HashMap<>(setup.properties);
      configuration.put(Constants.FRAMEWORK_STORAGE, storage.resolve("felix-cache").toString());
      configuration.put(
          Constants.FRAMEWORK_STORAGE_CLEAN, Constants.FRAMEWORK_STORAGE_CLEAN_ONFIRSTINIT);
      // don't register JVM-wide URL handlers: the framework runs in the test JVM
      configuration.put("felix.service.urlhandlers", "false");
      framework =
          ServiceLoader.load(FrameworkFactory.class).iterator().next().newFramework(configuration);
      framework.init();
      BundleContext context = framework.getBundleContext();

      List<Bundle> bundles = new ArrayList<>();
      List<Bundle> applicationBundles = new ArrayList<>();
      for (BundleSource source : setup.bundles) {
        Bundle bundle = install(context, source);
        (source.application ? applicationBundles : bundles).add(bundle);
      }
      checksBundle =
          context.installBundle("checks:" + CHECKS_PACKAGE, new ByteArrayInputStream(checksJar()));
      bundles.add(checksBundle);

      framework.start();
      // the application bundle's activator uses the others, so start it last
      for (Bundle bundle : bundles) {
        start(bundle);
      }
      for (Bundle bundle : applicationBundles) {
        start(bundle);
      }

      // Not getServiceReference: it only returns services whose classes the caller can use, and the
      // caller here, the system bundle, sees the test class path's copy of MailboxService.
      ServiceReference<?>[] references =
          context.getAllServiceReferences(MailboxService.class.getName(), null);
      if (references == null) {
        throw new IllegalStateException(
            "The application bundle did not register a " + MailboxService.class.getName());
      }
      service = context.getService(references[0]);
    } catch (Exception e) {
      IllegalStateException failure =
          new IllegalStateException("Could not start the OSGi framework", e);
      try {
        after();
      } catch (RuntimeException cleanupFailure) {
        failure.addSuppressed(cleanupFailure);
      }
      throw failure;
    }
  }

  @Override
  protected void after() {
    service = null;
    checksBundle = null;
    try {
      if (framework != null && (framework.getState() & (Bundle.STARTING | Bundle.ACTIVE)) != 0) {
        framework.stop();
        FrameworkEvent event = framework.waitForStop(STOP_TIMEOUT_MILLIS);
        if (event.getType() == FrameworkEvent.WAIT_TIMEDOUT) {
          throw new IllegalStateException("The OSGi framework did not stop in time");
        }
      }
    } catch (BundleException e) {
      throw new IllegalStateException("Could not stop the OSGi framework", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } finally {
      framework = null;
      deleteStorage();
    }
  }

  /**
   * Runs a check against the application's {@link MailboxService}, inside the framework.
   *
   * @param check a method reference to a public static method of a class of the {@code checks}
   *     package, for example {@code DefaultServiceChecks::checkService}. If the method's parameter
   *     is a subtype of {@link MailboxService}, the test fails unless the service implements it.
   */
  public <ServiceT> void runCheck(ServiceCheck<ServiceT> check) throws Exception {
    if (checksBundle == null || service == null) {
      throw new IllegalStateException("The OSGi framework is not running");
    }
    Method method = resolve(check);
    Class<?> expectedType = method.getParameterTypes()[0];
    if (!expectedType.isInstance(service)) {
      fail(
          String.format(
              "Expected the service to be a %s, but it is a %s",
              expectedType.getName(), service.getClass().getName()));
    }
    try {
      method.invoke(null, service);
    } catch (InvocationTargetException e) {
      Throwable cause = e.getCause();
      if (cause instanceof Exception) {
        throw (Exception) cause;
      } else if (cause instanceof Error) {
        throw (Error) cause;
      }
      throw e;
    }
  }

  /** Finds the method a check refers to, in the checks bundle. */
  private Method resolve(ServiceCheck<?> check) throws Exception {
    // A serializable lambda describes its target by name: the method reference can't be called
    // directly, as its classes come from the test class path, not from the bundles.
    Method writeReplace = check.getClass().getDeclaredMethod("writeReplace");
    writeReplace.setAccessible(true);
    SerializedLambda lambda = (SerializedLambda) writeReplace.invoke(check);
    String className = lambda.getImplClass().replace('/', '.');
    if (lambda.getImplMethodKind() != MethodHandleInfo.REF_invokeStatic
        || lambda.getCapturedArgCount() != 0
        || !className.startsWith(CHECKS_PACKAGE + ".")) {
      throw new IllegalArgumentException(
          String.format(
              "Pass a method reference to a static method of a class in %s, got %s.%s",
              CHECKS_PACKAGE, className, lambda.getImplMethodName()));
    }
    Class<?> checksClass = checksBundle.loadClass(className);
    for (Method method : checksClass.getMethods()) {
      String descriptor =
          MethodType.methodType(method.getReturnType(), method.getParameterTypes())
              .toMethodDescriptorString();
      if (method.getName().equals(lambda.getImplMethodName())
          && descriptor.equals(lambda.getImplMethodSignature())) {
        return method;
      }
    }
    throw new IllegalArgumentException(
        String.format(
            "No public method %s%s in %s",
            lambda.getImplMethodName(), lambda.getImplMethodSignature(), className));
  }

  private Bundle install(BundleContext context, BundleSource source) throws Exception {
    if (source.wrapInstructions == null) {
      return context.installBundle(source.location);
    }
    try (InputStream in = new ByteArrayInputStream(wrap(source))) {
      return context.installBundle("wrapped:" + source.location, in);
    }
  }

  private static void start(Bundle bundle) throws BundleException {
    if (bundle.getHeaders().get(Constants.FRAGMENT_HOST) == null) {
      bundle.start();
    }
  }

  /**
   * Turns a plain jar into a bundle with bnd. Like Pax URL's {@code wrap:} protocol, the manifest
   * is generated from scratch, and imports all the packages the jar uses, optionally, by default.
   */
  private static byte[] wrap(BundleSource source) throws Exception {
    try (Analyzer analyzer = new Analyzer()) {
      analyzer.setJar(Paths.get(source.location).toFile());
      analyzer.setProperty(Analyzer.IMPORT_PACKAGE, "*;resolution:=optional");
      // don't require an execution environment derived from the class files: some of these jars
      // were compiled for very old Java versions, which the framework doesn't advertise
      analyzer.setProperty(Analyzer.NOEE, "true");
      source.wrapInstructions.forEach(analyzer::setProperty);
      Manifest manifest = analyzer.calcManifest();
      if (!analyzer.isOk()) {
        throw new IllegalStateException(
            "Could not wrap " + source.location + ": " + analyzer.getErrors());
      }
      analyzer.getJar().setManifest(manifest);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      analyzer.getJar().write(out);
      return out.toByteArray();
    }
  }

  /** Builds the bundle that holds the classes of the checks package. */
  private static byte[] checksJar() throws IOException, URISyntaxException {
    Path classes =
        Paths.get(
            DefaultServiceChecks.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    Path packageDir = classes.resolve(CHECKS_PACKAGE.replace('.', '/'));

    Manifest manifest = new Manifest();
    Attributes attributes = manifest.getMainAttributes();
    attributes.put(Attributes.Name.MANIFEST_VERSION, "1.0");
    attributes.putValue(Constants.BUNDLE_MANIFESTVERSION, "2");
    attributes.putValue(Constants.BUNDLE_SYMBOLICNAME, CHECKS_PACKAGE);
    attributes.putValue(Constants.DYNAMICIMPORT_PACKAGE, "*");

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    try (JarOutputStream jar = new JarOutputStream(out, manifest);
        Stream<Path> files = Files.list(packageDir)) {
      for (Path file : files.filter(Files::isRegularFile).sorted().collect(Collectors.toList())) {
        jar.putNextEntry(new JarEntry(classes.relativize(file).toString().replace('\\', '/')));
        Files.copy(file, jar);
        jar.closeEntry();
      }
    }
    return out.toByteArray();
  }

  private void deleteStorage() {
    if (storage == null) {
      return;
    }
    try (Stream<Path> paths = Files.walk(storage)) {
      for (Path path : paths.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) {
        Files.delete(path);
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } finally {
      storage = null;
    }
  }

  /** What to provision in the framework, as collected from {@link OsgiOption}s. */
  public static final class Setup {

    private final List<BundleSource> bundles = new ArrayList<>();
    private final Map<String, String> properties = new LinkedHashMap<>();

    private Setup() {}

    /**
     * Installs a bundle, from a location such as {@code file:...} or {@code reference:file:...}.
     */
    public Setup bundle(String location) {
      bundles.add(new BundleSource(location, null, false));
      return this;
    }

    /** Installs the application bundle, which is started after all the other bundles. */
    public Setup applicationBundle(String location) {
      bundles.add(new BundleSource(location, null, true));
      return this;
    }

    /**
     * Installs a plain jar, wrapped into a bundle with the given bnd instructions (for example
     * {@code Export-Package} or {@code Bundle-SymbolicName}).
     */
    public Setup wrappedBundle(Path jar, Map<String, String> bndInstructions) {
      bundles.add(new BundleSource(jar.toString(), bndInstructions, false));
      return this;
    }

    /** Sets a framework property, which bundles read with {@link BundleContext#getProperty}. */
    public Setup property(String key, String value) {
      properties.put(key, value);
      return this;
    }
  }

  private static final class BundleSource {
    final String location;
    final Map<String, String> wrapInstructions;
    final boolean application;

    BundleSource(String location, Map<String, String> wrapInstructions, boolean application) {
      this.location = location;
      this.wrapInstructions = wrapInstructions;
      this.application = application;
    }
  }
}
