package org.apache.struts.action;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;

/**
 * A class that encapsulates messages. Messages can be either global or they
 * are specific to a particular bean property.
 *
 * <p>Ported from weblegacy/struts1 1.5.x
 * (org.apache.struts.action.ActionMessages).</p>
 */
public class ActionMessages implements Serializable {

    private static final long serialVersionUID = -4363118850236216381L;

    private static final Comparator<ActionMessageItem> ACTION_ITEM_COMPARATOR =
        (first, second) -> first.getOrder() - second.getOrder();

    /**
     * The "property name" marker to use for global messages.
     */
    public static final String GLOBAL_MESSAGE =
        "org.apache.struts.action.GLOBAL_MESSAGE";

    /**
     * Have the messages been retrieved from this object?
     */
    protected boolean accessed = false;

    /**
     * The accumulated messages for each property, keyed by property name.
     */
    protected HashMap<String, ActionMessageItem> messages = new HashMap<>();

    /**
     * The current property order counter.
     */
    protected int iCount = 0;

    public ActionMessages() {
        super();
    }

    /**
     * Create a copy initialized with the given messages.
     */
    public ActionMessages(ActionMessages messages) {
        super();
        this.add(messages);
    }

    /**
     * Add a message to the set of messages for the specified property.
     */
    public void add(String property, ActionMessage message) {
        ActionMessageItem item = messages.get(property);
        List<ActionMessage> list;
        if (item == null) {
            list = new ArrayList<>();
            item = new ActionMessageItem(list, iCount++, property);
            messages.put(property, item);
        } else {
            list = item.getList();
        }
        list.add(message);
    }

    /**
     * Add all messages from the given collection.
     */
    public void add(ActionMessages actionMessages) {
        if (actionMessages == null) {
            return;
        }
        Iterator<String> props = actionMessages.properties();
        while (props.hasNext()) {
            String property = props.next();
            Iterator<ActionMessage> msgs = actionMessages.get(property);
            while (msgs.hasNext()) {
                this.add(property, msgs.next());
            }
        }
    }

    /**
     * Clear all messages recorded by this object.
     */
    public void clear() {
        messages.clear();
        accessed = false;
    }

    /**
     * Return true when no messages are recorded.
     */
    public boolean isEmpty() {
        return messages.isEmpty();
    }

    /**
     * Return all recorded messages, ordered by the initial property order.
     */
    public Iterator<ActionMessage> get() {
        this.accessed = true;
        if (messages.isEmpty()) {
            return Collections.emptyListIterator();
        }
        ActionMessageItem[] items =
            messages.values().toArray(new ActionMessageItem[0]);
        Arrays.sort(items, ACTION_ITEM_COMPARATOR);
        ArrayList<ActionMessage> results = new ArrayList<>();
        for (ActionMessageItem item : items) {
            results.addAll(item.getList());
        }
        return results.iterator();
    }

    /**
     * Return the messages for a specific property.
     */
    public Iterator<ActionMessage> get(String property) {
        this.accessed = true;
        ActionMessageItem item = messages.get(property);
        return (item == null) ? Collections.emptyListIterator()
            : item.getList().iterator();
    }

    /**
     * Return true when the messages have been accessed.
     */
    public boolean isAccessed() {
        return accessed;
    }

    /**
     * Return the property names, ordered by their initial addition.
     */
    public Iterator<String> properties() {
        if (messages.isEmpty()) {
            return Collections.emptyListIterator();
        }
        ActionMessageItem[] items =
            messages.values().toArray(new ActionMessageItem[0]);
        Arrays.sort(items, ACTION_ITEM_COMPARATOR);
        ArrayList<String> results = new ArrayList<>(items.length);
        for (ActionMessageItem item : items) {
            results.add(item.getProperty());
        }
        return results.iterator();
    }

    /**
     * Return the number of messages for all properties.
     */
    public int size() {
        int total = 0;
        for (ActionMessageItem item : messages.values()) {
            total += item.getList().size();
        }
        return total;
    }

    /**
     * Return the number of messages for the specified property.
     */
    public int size(String property) {
        ActionMessageItem item = messages.get(property);
        return (item == null) ? 0 : item.getList().size();
    }

    @Override
    public String toString() {
        return messages.toString();
    }

    /**
     * A set of messages associated with a property and its addition order.
     */
    protected class ActionMessageItem implements Serializable {

        private static final long serialVersionUID = 6569527708054508739L;

        protected List<ActionMessage> list;

        protected int iOrder;

        protected String property;

        public ActionMessageItem(List<ActionMessage> list, int iOrder,
            String property) {
            this.list = list;
            this.iOrder = iOrder;
            this.property = property;
        }

        public List<ActionMessage> getList() {
            return list;
        }

        public void setList(List<ActionMessage> list) {
            this.list = list;
        }

        public int getOrder() {
            return iOrder;
        }

        public void setOrder(int iOrder) {
            this.iOrder = iOrder;
        }

        public String getProperty() {
            return property;
        }

        public void setProperty(String property) {
            this.property = property;
        }

        @Override
        public String toString() {
            return list.toString();
        }
    }
}
