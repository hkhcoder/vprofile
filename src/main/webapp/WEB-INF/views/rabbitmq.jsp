<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="RabbitMQ"/>
<c:set var="activeNav" value="stack"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<%@ include file="/WEB-INF/views/includes/nav.jspf" %>
<main class="container py-4" style="max-width:820px">
    <div class="vp-demo-head mb-3">
        <h1 class="h3 fw-bold mb-1"><i class="bi bi-check-circle-fill me-2"></i>RabbitMQ Initiated</h1>
        <p class="mb-0 opacity-75">The app is connected to RabbitMQ <c:out value="${version}"/> at <c:out value="${host}"/>:<c:out value="${port}"/>.</p>
    </div>

    <div class="row g-3">
        <div class="col-sm-4"><div class="vp-card p-3 text-center"><div class="fs-2 fw-bold">${published}</div><div class="vp-muted vp-small">events published</div></div></div>
        <div class="col-sm-4"><div class="vp-card p-3 text-center"><div class="fs-2 fw-bold">${consumed}</div><div class="vp-muted vp-small">events consumed</div></div></div>
        <div class="col-sm-4"><div class="vp-card p-3 text-center"><div class="fs-2 fw-bold">${empty queueMessages ? 0 : queueMessages}</div><div class="vp-muted vp-small">waiting in the queue</div></div></div>
    </div>
    <p class="vp-muted vp-small mt-2">Counts since this app server (<c:out value="${serverName}"/>) started.</p>

    <div class="vp-card p-4 mt-3">
        <h2 class="h6 fw-bold">How notifications travel</h2>
        <ol class="mb-3">
            <li>You like, comment or follow. The app saves it in MySQL.</li>
            <li>The app publishes a small message such as <code>LIKE|7|12|105</code> to the topic exchange <code><c:out value="${exchange}"/></code>.</li>
            <li>The exchange routes it into the durable queue <code><c:out value="${queue}"/></code>.</li>
            <li>A listener in the app takes it from the queue and writes the notification. The bell icon shows it.</li>
        </ol>
        <dl class="vp-kv mb-0">
            <dt>Broker</dt><dd><c:out value="${host}"/>:<c:out value="${port}"/> (user <c:out value="${user}"/>)</dd>
            <dt>Server version</dt><dd><c:out value="${version}"/></dd>
            <dt>Exchange</dt><dd><code><c:out value="${exchange}"/></code> (topic)</dd>
            <dt>Queue</dt><dd><code><c:out value="${queue}"/></code> · ${empty queueConsumers ? 0 : queueConsumers} consumers</dd>
            <dt>Direct to MySQL</dt><dd>${fallbacks} (events written without RabbitMQ because it was down)</dd>
        </dl>
    </div>
</main>
<%@ include file="/WEB-INF/views/includes/footer.jspf" %>
