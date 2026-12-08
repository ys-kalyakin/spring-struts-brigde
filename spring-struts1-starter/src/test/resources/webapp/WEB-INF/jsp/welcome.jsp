<%@ taglib prefix="bean" uri="http://struts.apache.org/tags-bean" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<html>
<body>
<h1><bean:message key="welcome.heading"/></h1>
<p>form-name=<bean:write name="testForm" property="name"/></p>
<p>spring-message=<spring:message code="app.greeting"/></p>
</body>
</html>
