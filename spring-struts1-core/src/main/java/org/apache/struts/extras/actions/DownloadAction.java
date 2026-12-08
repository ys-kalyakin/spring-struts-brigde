package org.apache.struts.extras.actions;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;

/**
 * Abstract base class that minimizes the amount of special coding needed to
 * download a file. An extending class implements {@link #getStreamInfo} and
 * optionally overrides {@link #getBufferSize}.
 *
 * <p>Ported from weblegacy/struts1 1.5.x
 * (org.apache.struts.extras.actions.DownloadAction).</p>
 */
public abstract class DownloadAction extends BaseAction {

    private static final long serialVersionUID = -4571392707311277980L;

    /** Default transfer buffer size, in bytes. */
    protected static final int DEFAULT_BUFFER_SIZE = 4096;

    /**
     * Return the information on the stream to download.
     */
    protected abstract StreamInfo getStreamInfo(ActionMapping mapping,
        ActionForm form, HttpServletRequest request,
        HttpServletResponse response) throws Exception;

    /**
     * Return the transfer buffer size; subclasses may override.
     */
    protected int getBufferSize() {
        return DEFAULT_BUFFER_SIZE;
    }

    /**
     * Stream the selected content and complete the response.
     */
    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
        HttpServletRequest request, HttpServletResponse response)
        throws Exception {
        StreamInfo info = getStreamInfo(mapping, form, request, response);
        String contentType = info.getContentType();

        try (InputStream in = info.getInputStream()) {
            response.setContentType(contentType);
            copy(in, response.getOutputStream());
        }

        return null;
    }

    /**
     * Copy bytes from the input stream to the output stream.
     *
     * @return the number of bytes copied
     */
    public int copy(InputStream input, OutputStream output)
        throws IOException {
        byte[] buffer = new byte[getBufferSize()];
        int count = 0;
        int n = 0;

        while (-1 != (n = input.read(buffer))) {
            output.write(buffer, 0, n);
            count += n;
        }

        return count;
    }

    /**
     * The content type and the input stream of the content to download.
     */
    public interface StreamInfo {

        /** Return the content type of the stream. */
        String getContentType();

        /** Return an input stream; the action closes it. */
        InputStream getInputStream() throws IOException;
    }

    /**
     * Downloads a file from disk.
     */
    public static class FileStreamInfo implements StreamInfo {

        private final String contentType;

        private final File file;

        public FileStreamInfo(String contentType, File file) {
            this.contentType = contentType;
            this.file = file;
        }

        @Override
        public String getContentType() {
            return this.contentType;
        }

        @Override
        public InputStream getInputStream() throws IOException {
            FileInputStream fis = new FileInputStream(file);
            return new BufferedInputStream(fis);
        }
    }

    /**
     * Downloads a web application resource.
     */
    public static class ResourceStreamInfo implements StreamInfo {

        private final String contentType;

        private final ServletContext context;

        private final String path;

        public ResourceStreamInfo(String contentType, ServletContext context,
            String path) {
            this.contentType = contentType;
            this.context = context;
            this.path = path;
        }

        @Override
        public String getContentType() {
            return this.contentType;
        }

        @Override
        public InputStream getInputStream() throws IOException {
            return context.getResourceAsStream(path);
        }
    }
}
