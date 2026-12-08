package org.apache.struts.spring.boot;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.struts.action.Action;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;

/**
 * Test action that exposes the classic FormFile view of a Spring-resolved
 * multipart request.
 */
public class UploadAction extends Action {

    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
        HttpServletRequest request, HttpServletResponse response)
        throws Exception {
        UploadForm uploadForm = (UploadForm) form;
        response.setContentType("text/plain");
        response.getWriter().write("struts:" + (uploadForm.getFile() == null
            ? "null" : uploadForm.getFile().getFileName()));
        return null;
    }
}
