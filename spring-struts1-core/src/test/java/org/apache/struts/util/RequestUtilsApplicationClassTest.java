package org.apache.struts.util;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.apache.struts.fixtures.FixtureForm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reference behavior of the application class-loading helpers.
 */
class RequestUtilsApplicationClassTest {

    @Test
    void explicitClassLoaderIsUsed() throws Exception {
        RecordingClassLoader loader = new RecordingClassLoader();

        Class<?> loaded = RequestUtils.applicationClass(
            FixtureForm.class.getName(), loader);

        assertEquals(FixtureForm.class, loaded);
        assertTrue(loader.loaded.contains(FixtureForm.class.getName()));
    }

    @Test
    void nullClassLoaderFallsBackToTheContextLoader() throws Exception {
        RecordingClassLoader loader = new RecordingClassLoader();
        Thread thread = Thread.currentThread();
        ClassLoader original = thread.getContextClassLoader();
        thread.setContextClassLoader(loader);
        try {
            Class<?> loaded = RequestUtils.applicationClass(
                FixtureForm.class.getName(), null);

            assertEquals(FixtureForm.class, loaded);
            assertTrue(loader.loaded.contains(FixtureForm.class.getName()));
        } finally {
            thread.setContextClassLoader(original);
        }
    }

    @Test
    void oneArgumentOverloadDelegatesToTheContextLoader() throws Exception {
        RecordingClassLoader loader = new RecordingClassLoader();
        Thread thread = Thread.currentThread();
        ClassLoader original = thread.getContextClassLoader();
        thread.setContextClassLoader(loader);
        try {
            assertEquals(FixtureForm.class,
                RequestUtils.applicationClass(FixtureForm.class.getName()));
            assertTrue(loader.loaded.contains(FixtureForm.class.getName()));
        } finally {
            thread.setContextClassLoader(original);
        }
    }

    @Test
    void applicationInstanceUsesTheSameLoaderSelection() throws Exception {
        RecordingClassLoader loader = new RecordingClassLoader();

        Object instance = RequestUtils.applicationInstance(
            FixtureForm.class.getName(), loader);

        assertInstanceOf(FixtureForm.class, instance);
        assertTrue(loader.loaded.contains(FixtureForm.class.getName()));
    }

    /** Records every class it is asked to load and delegates to the parent. */
    static class RecordingClassLoader extends ClassLoader {

        private final List<String> loaded = new ArrayList<>();

        RecordingClassLoader() {
            super(RequestUtilsApplicationClassTest.class.getClassLoader());
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve)
            throws ClassNotFoundException {
            loaded.add(name);
            return super.loadClass(name, resolve);
        }
    }
}
