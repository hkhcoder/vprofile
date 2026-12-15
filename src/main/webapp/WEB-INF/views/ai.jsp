<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="AI assistant"/>
<c:set var="activeNav" value="stack"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<%@ include file="/WEB-INF/views/includes/nav.jspf" %>
<main class="container py-4" style="max-width:820px">
    <c:choose>
        <c:when test="${ai.reachable and ai.modelInstalled}">
            <div class="vp-demo-head mb-3">
                <h1 class="h3 fw-bold mb-1"><i class="bi bi-stars me-2"></i>AI assistant is online</h1>
                <p class="mb-0 opacity-75">The app talks to Ollama <c:out value="${ai.version}"/> at <c:out value="${ai.url}"/>, model <strong><c:out value="${ai.model}"/></strong>.</p>
            </div>
        </c:when>
        <c:when test="${ai.reachable}">
            <div class="vp-card p-4 mb-3 border border-warning">
                <h1 class="h3 fw-bold text-warning-emphasis mb-1"><i class="bi bi-exclamation-triangle-fill me-2"></i>Model not installed</h1>
                <p class="mb-0">Ollama <c:out value="${ai.version}"/> is running at <c:out value="${ai.url}"/>, but the model <code><c:out value="${ai.model}"/></code> is not there yet.
                    On ai01 run <code>ollama pull <c:out value="${ai.model}"/></code>.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="vp-card p-4 mb-3 border border-danger">
                <h1 class="h3 fw-bold text-danger mb-1"><i class="bi bi-x-octagon-fill me-2"></i>AI Connection Failed</h1>
                <p class="mb-2">The app cannot reach Ollama at <code><c:out value="${ai.url}"/></code> (<c:out value="${ai.problem}"/>).</p>
                <p class="vp-muted vp-small mb-0">The rest of the site keeps working; only the AI buttons and vBot are off.
                    Check on ai01: <code>systemctl status ollama</code>, and that it listens on all interfaces
                    (<code>OLLAMA_HOST=0.0.0.0</code>) with port 11434 open.</p>
            </div>
        </c:otherwise>
    </c:choose>

    <div class="row g-3">
        <div class="col-sm-3"><div class="vp-card p-3 text-center"><div class="fs-2 fw-bold">${client.requests}</div><div class="vp-muted vp-small">AI requests</div></div></div>
        <div class="col-sm-3"><div class="vp-card p-3 text-center"><div class="fs-2 fw-bold">${client.failures}</div><div class="vp-muted vp-small">failed</div></div></div>
        <div class="col-sm-3"><div class="vp-card p-3 text-center"><div class="fs-2 fw-bold"><fmt:formatNumber value="${client.averageMillis / 1000}" maxFractionDigits="1"/> s</div><div class="vp-muted vp-small">average answer time</div></div></div>
        <div class="col-sm-3"><div class="vp-card p-3 text-center"><div class="fs-2 fw-bold"><fmt:formatNumber value="${client.lastTokensPerSecond}" maxFractionDigits="1"/></div><div class="vp-muted vp-small">tokens per second</div></div></div>
    </div>
    <p class="vp-muted vp-small mt-2">Counts since this app server (<c:out value="${serverName}"/>) started.</p>

    <div class="vp-card p-4 mt-3">
        <h2 class="h6 fw-bold"><i class="bi bi-chat-dots me-1"></i>Try the model</h2>
        <form method="post" action="${contextPath}/user/ai" class="d-flex gap-2" onsubmit="var b=this.querySelector('button');b.disabled=true;b.textContent='Thinking...'">
            <vp:csrf/>
            <input class="form-control" name="question" maxlength="500" required placeholder="e.g. What does a reverse proxy do?" value="<c:out value='${question}'/>">
            <button class="btn btn-primary text-nowrap" type="submit">Ask</button>
        </form>
        <c:if test="${not empty answer}">
            <div class="vp-ai-answer mt-3"><c:out value="${answer}"/></div>
            <div class="vp-muted vp-small mt-1">Answered in <fmt:formatNumber value="${answerMillis / 1000}" maxFractionDigits="1"/> s by <c:out value="${ai.model}"/> on ai01.</div>
        </c:if>
        <c:if test="${not empty askError}">
            <div class="vp-ai-note text-danger mt-3"><i class="bi bi-exclamation-triangle me-1"></i><c:out value="${askError}"/></div>
        </c:if>
    </div>

    <div class="vp-card p-4 mt-3">
        <h2 class="h6 fw-bold">Where the AI is used</h2>
        <ul class="mb-3">
            <li><strong>Improve with AI</strong> on the home page composer, and <strong>Suggest a bio</strong> on Edit profile.
                The app calls Ollama directly and waits for the answer (a synchronous HTTP call).</li>
            <li><strong>@vbot</strong>: mention <a href="${contextPath}/people?q=vbot">vBot</a> in a post or comment. The app puts a message
                such as <code>243|0</code> on RabbitMQ (exchange <code>vprofile.events</code>, routing key <code>ai.vbot</code>).
                A worker takes it from the queue <code><c:out value="${vbotQueue}"/></code>, asks the model, and posts the answer as a comment.
                Nobody waits for the model, which is why slow work goes through a queue.</li>
        </ul>
        <dl class="vp-kv mb-0">
            <dt>Ollama server</dt><dd><c:out value="${ai.url}"/><c:if test="${ai.reachable}"> · version <c:out value="${ai.version}"/></c:if></dd>
            <dt>Model</dt><dd><code><c:out value="${ai.model}"/></code>
                <c:if test="${ai.modelInstalled}"> · <fmt:formatNumber value="${ai.modelSizeMb}"/> MB · ${ai.modelLoaded ? 'loaded in memory' : 'not loaded yet (the first answer takes longer)'}</c:if></dd>
            <c:if test="${not empty ai.installed}">
                <dt>Installed models</dt><dd><c:forEach items="${ai.installed}" var="m" varStatus="s"><code><c:out value="${m}"/></code>${s.last ? '' : ', '}</c:forEach></dd>
            </c:if>
            <dt>CPU threads</dt><dd>${client.threads > 0 ? client.threads : 'chosen by Ollama'} <span class="vp-muted vp-small ms-1">(ollama.threads)</span></dd>
            <dt>Last answer</dt><dd><fmt:formatNumber value="${client.lastMillis / 1000}" maxFractionDigits="1"/> s</dd>
            <dt>vBot</dt><dd>${vbotRequested} asked · ${vbotReplied} answered · ${empty vbotWaiting ? 0 : vbotWaiting} waiting in the queue
                <c:if test="${vbotOffline > 0}"> · ${vbotOffline} "I'm offline" replies</c:if>
                <c:if test="${vbotSkipped > 0}"> · ${vbotSkipped} not sent (RabbitMQ down)</c:if></dd>
        </dl>
    </div>
</main>
<%@ include file="/WEB-INF/views/includes/footer.jspf" %>
