package org.apache.struts.action;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.apache.struts.config.ForwardConfig;
import org.apache.struts.util.ResponseUtils;

/**
 * An {@link ActionForward} subclass designed for redirects, with support for
 * adding request parameters at runtime.
 *
 * <p>Parameters are URL-encoded when they are added, so the path returned by
 * {@link #getPath()} is ready for <code>sendRedirect</code>. Repeated
 * parameter names produce repeated parameters, and an optional anchor is
 * appended after the query string.</p>
 *
 * <p>Ported from weblegacy/struts1 1.5.x
 * (org.apache.struts.action.ActionRedirect).</p>
 */
public class ActionRedirect extends ActionForward {

    private static final long serialVersionUID = 8517719991325106538L;

    /** Default allocation size for string buffers. */
    private static final int DEFAULT_BUFFER_SIZE = 256;

    /**
     * The redirect parameters. Each entry is either a <code>String</code> or
     * a <code>String[]</code> depending on whether it has one or more values.
     */
    protected HashMap<String, Object> parameterValues = new HashMap<>();

    /** The encoded anchor value, if any. */
    protected String anchorValue = null;

    /**
     * Construct a new instance with redirect set to <code>true</code>.
     */
    public ActionRedirect() {
        setRedirect(true);
    }

    /**
     * Construct a new instance with the specified path.
     *
     * @param path path for this instance
     */
    public ActionRedirect(String path) {
        super(path);
        setRedirect(true);
    }

    /**
     * Construct a new instance with the specified values.
     *
     * @param name   name of this instance
     * @param path   path for this instance
     * @param module module prefix, if any
     */
    public ActionRedirect(String name, String path, String module) {
        super(name, path, true);
        setModule(module);
    }

    /**
     * Construct a new instance copying the configuration of an existing
     * forward: name, path, module and arbitrary properties. The redirect flag
     * is always set to <code>true</code>.
     *
     * @param baseConfig the forward configuration to copy
     */
    public ActionRedirect(ForwardConfig baseConfig) {
        setName(baseConfig.getName());
        setPath(baseConfig.getPath());
        setModule(baseConfig.getModule());
        setRedirect(true);
        inheritProperties(baseConfig);
    }

    /**
     * Add a parameter value. A <code>null</code> value is added as an empty
     * string. Repeated calls with the same name accumulate values.
     *
     * @param fieldName the parameter name
     * @param valueObj  the parameter value
     * @return this instance
     */
    public ActionRedirect addParameter(String fieldName, Object valueObj) {
        if (valueObj instanceof String[] values) {
            for (String value : values) {
                addParameter(fieldName, (Object) value);
            }
            return this;
        }
        String value = (valueObj != null) ? valueObj.toString() : "";
        value = ResponseUtils.encodeURL(value);

        Object currentValue = parameterValues.get(fieldName);
        if (currentValue == null) {
            parameterValues.put(fieldName, value);
        } else if (currentValue instanceof String currentString) {
            parameterValues.put(fieldName,
                new String[] { currentString, value });
        } else if (currentValue instanceof String[] currentValues) {
            String[] newValues = Arrays.copyOf(currentValues,
                currentValues.length + 1);
            newValues[currentValues.length] = value;
            parameterValues.put(fieldName, newValues);
        }
        return this;
    }

    /**
     * Set the anchor appended to the path. A <code>null</code> value clears
     * the anchor.
     *
     * @param anchorValue the anchor value
     * @return this instance
     */
    public ActionRedirect setAnchor(String anchorValue) {
        this.anchorValue = (anchorValue != null)
            ? ResponseUtils.encodeURL(anchorValue)
            : null;
        return this;
    }

    /**
     * Return the original path without the parameters added at runtime.
     *
     * @return the original path
     */
    public String getOriginalPath() {
        return super.getPath();
    }

    /**
     * Return the path including the parameters and the anchor.
     *
     * @return the path for this redirect
     */
    @Override
    public String getPath() {
        String originalPath = getOriginalPath();
        if (originalPath == null) {
            return null;
        }
        String parameterString = getParameterString();
        String anchorString = getAnchorString();

        StringBuilder result = new StringBuilder(originalPath);
        if (!parameterString.isEmpty()) {
            String parameterSeparator = "?";
            boolean needsParameterSeparator = true;

            int parameterStartIndex = originalPath.indexOf("?");
            if (parameterStartIndex > 0) {
                needsParameterSeparator =
                    parameterStartIndex != originalPath.length() - 1;
                if (needsParameterSeparator) {
                    parameterSeparator = "&";
                }
            }
            if (needsParameterSeparator) {
                result.append(parameterSeparator);
            }
            result.append(parameterString);
        }
        result.append(anchorString);
        return result.toString();
    }

    /**
     * Return the encoded anchor with a leading <code>#</code>, or an empty
     * string when no anchor is set.
     *
     * @return the anchor part of the path
     */
    public String getAnchorString() {
        return (anchorValue != null) ? "#" + anchorValue : "";
    }

    /**
     * Return the encoded parameters without a leading <code>?</code>.
     *
     * @return the query string part of the path
     */
    public String getParameterString() {
        StringBuilder result = new StringBuilder(DEFAULT_BUFFER_SIZE);
        Iterator<Map.Entry<String, Object>> iterator =
            parameterValues.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Object> entry = iterator.next();
            Object value = entry.getValue();
            if (value instanceof String stringValue) {
                result.append(entry.getKey()).append('=')
                    .append(stringValue);
            } else if (value instanceof String[] values) {
                for (int i = 0; i < values.length; i++) {
                    result.append(entry.getKey()).append('=')
                        .append(values[i]);
                    if (i < values.length - 1) {
                        result.append('&');
                    }
                }
            }
            if (iterator.hasNext()) {
                result.append('&');
            }
        }
        return result.toString();
    }

    @Override
    public String toString() {
        return "ActionRedirect [originalPath=" + getOriginalPath()
            + ";parameterString=" + getParameterString()
            + ";anchorString=" + getAnchorString() + "]";
    }
}
