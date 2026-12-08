package org.apache.struts.util;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import org.apache.struts.action.ActionForm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for image-button form population.
 */
class ImageButtonPopulationTest {

    @Test
    void coordinatesPopulateAndMarkSelected() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("image.x", "10");
        request.addParameter("image.y", "20");
        ImageForm form = new ImageForm();

        RequestUtils.populate(form, request);

        assertEquals("10", form.getImage().getX());
        assertEquals("20", form.getImage().getY());
        assertTrue(form.getImage().isSelected());
    }

    @Test
    void missingCoordinatesLeaveButtonUnselected() throws Exception {
        ImageForm form = new ImageForm();

        RequestUtils.populate(form, new MockHttpServletRequest());

        assertFalse(form.getImage().isSelected());
    }

    public static class ImageForm extends ActionForm {

        private static final long serialVersionUID = 1L;

        private ImageButtonBean image = new ImageButtonBean();

        public ImageButtonBean getImage() {
            return image;
        }

        public void setImage(ImageButtonBean image) {
            this.image = image;
        }
    }
}
