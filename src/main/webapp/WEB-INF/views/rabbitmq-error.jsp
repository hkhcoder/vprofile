<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="RabbitMQ"/>
<c:set var="activeNav" value="stack"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<%@ include file="/WEB-INF/views/includes/nav.jspf" %>
<main class="container py-4" style="max-width:820px">
    <div class="vp-card p-4 border-start border-danger border-4">
        <h1 class="h3 fw-bold text-danger"><i class="bi bi-x-octagon-fill me-2"></i>RabbitMQ Connection Failed</h1>
        <p>The app could not reach RabbitMQ at <strong><c:out value="${host}"/>:<c:out value="${port}"/></strong> as user <strong><c:out value="${user}"/></strong>.</p>
        <p class="vp-muted vp-small mb-3">Error: <code><c:out value="${problem}"/></code></p>
        <h2 class="h6 fw-bold">Things to check</h2>
        <ul class="mb-0">
            <li>Is the service running on rmq01? <code>systemctl status rabbitmq-server</code></li>
            <li>Is port 5672 open in the firewall? <code>firewall-cmd --list-ports</code></li>
            <li>Does the user exist? <code>rabbitmqctl list_users</code></li>
            <li>Do <code>rabbitmq.address</code> and the credentials in application.properties match?</li>
        </ul>
        <p class="vp-muted vp-small mt-3 mb-0">The rest of the site keeps working: notifications are written straight to MySQL while RabbitMQ is down.</p>
    </div>
</main>
<%@ include file="/WEB-INF/views/includes/footer.jspf" %>
