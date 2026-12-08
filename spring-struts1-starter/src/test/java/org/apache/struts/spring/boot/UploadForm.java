package org.apache.struts.spring.boot;

import org.apache.struts.action.ActionForm;
import org.apache.struts.upload.FormFile;

/**
 * Test form for the mixed Spring/classic multipart mode.
 */
public class UploadForm extends ActionForm {

    private static final long serialVersionUID = 1L;

    private FormFile file;

    public FormFile getFile() {
        return file;
    }

    public void setFile(FormFile file) {
        this.file = file;
    }
}
