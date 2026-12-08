package org.apache.struts.extras.actions;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;

import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Reference behavior of {@link DownloadAction} and its stream types.
 */
class DownloadActionTest {

    @Test
    void fileContentIsStreamedWithContentTypeAndNoForward() throws Exception {
        Path file = Files.createTempFile("download", ".txt");
        Files.writeString(file, "payload", StandardCharsets.UTF_8);
        try {
            DownloadAction action = new FileDownloadAction(file.toFile(), -1);
            MockHttpServletResponse response = new MockHttpServletResponse();

            ActionForward forward = action.execute(new ActionMapping(), null,
                new MockHttpServletRequest(), response);

            assertNull(forward);
            assertEquals("text/plain", response.getContentType());
            assertArrayEquals("payload".getBytes(StandardCharsets.UTF_8),
                response.getContentAsByteArray());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void resourceContentIsStreamedThroughTheServletContext() throws Exception {
        MockServletContext context = new MockServletContext(
            "classic-webapp", new DefaultResourceLoader());
        DownloadAction action = new ResourceDownloadAction(context);

        MockHttpServletResponse response = new MockHttpServletResponse();
        ActionForward forward = action.execute(new ActionMapping(), null,
            new MockHttpServletRequest(), response);

        assertNull(forward);
        assertEquals("application/xml", response.getContentType());
        assertEquals("<?xml", response.getContentAsString()
            .substring(0, 5));
    }

    @Test
    void copyReportsTheCopiedByteCount() throws Exception {
        DownloadAction action = new FileDownloadAction(null, -1);
        byte[] payload = "1234567".getBytes(StandardCharsets.UTF_8);

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        int copied = action.copy(new ByteArrayInputStream(payload), output);

        assertEquals(payload.length, copied);
        assertArrayEquals(payload, output.toByteArray());
    }

    @Test
    void overriddenBufferSizeControlsTheWriteChunks() throws Exception {
        DownloadAction action = new FileDownloadAction(null, 3);
        byte[] payload = "1234567".getBytes(StandardCharsets.UTF_8);
        RecordingOutputStream output = new RecordingOutputStream();

        int copied = action.copy(new ByteArrayInputStream(payload), output);

        assertEquals(payload.length, copied);
        assertEquals(java.util.List.of(3, 3, 1), output.chunkSizes);
    }

    static class FileDownloadAction extends DownloadAction {

        private static final long serialVersionUID = 1L;

        private final transient File file;

        private final int bufferSize;

        FileDownloadAction(File file, int bufferSize) {
            this.file = file;
            this.bufferSize = bufferSize;
        }

        @Override
        protected StreamInfo getStreamInfo(ActionMapping mapping,
            ActionForm form, jakarta.servlet.http.HttpServletRequest request,
            jakarta.servlet.http.HttpServletResponse response) {
            return new FileStreamInfo("text/plain", file);
        }

        @Override
        protected int getBufferSize() {
            return bufferSize < 0 ? super.getBufferSize() : bufferSize;
        }
    }

    static class ResourceDownloadAction extends DownloadAction {

        private static final long serialVersionUID = 1L;

        private final transient MockServletContext context;

        ResourceDownloadAction(MockServletContext context) {
            this.context = context;
        }

        @Override
        protected StreamInfo getStreamInfo(ActionMapping mapping,
            ActionForm form, jakarta.servlet.http.HttpServletRequest request,
            jakarta.servlet.http.HttpServletResponse response) {
            return new ResourceStreamInfo("application/xml", context,
                "/WEB-INF/struts-config.xml");
        }
    }

    static class RecordingOutputStream extends OutputStream {

        private final java.util.List<Integer> chunkSizes =
            new java.util.ArrayList<>();

        @Override
        public void write(int b) {
            chunkSizes.add(1);
        }

        @Override
        public void write(byte[] bytes, int offset, int length) {
            chunkSizes.add(length);
        }
    }
}
