<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="Home"/>
<c:set var="activeNav" value="home"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<%@ include file="/WEB-INF/views/includes/nav.jspf" %>
<c:set var="mp" value="${myProfile.profile}"/>
<main class="container-xl py-4">
    <div class="row g-4">
        <%-- Left: my profile card --%>
        <aside class="col-lg-3 d-none d-lg-block">
            <div class="vp-sticky">
                <div class="vp-card overflow-hidden">
                    <div class="vp-cover vp-cover-sm" style="<c:if test="${not empty mp.coverImageId}">background-image:url(${contextPath}/img/${mp.coverImageId})</c:if>"></div>
                    <div class="text-center px-3 pb-3">
                        <div style="margin-top:-38px"><vp:avatar user="${mp.summary}" size="76" cssClass="vp-ring"/></div>
                        <a class="vp-name d-block mt-2 fs-5" href="${contextPath}/u/${mp.id}"><c:out value="${mp.name}"/></a>
                        <div class="vp-muted vp-small"><c:out value="${empty mp.jobTitle ? '@' += mp.username : mp.jobTitle}"/></div>
                        <div class="d-flex justify-content-around mt-3">
                            <a class="vp-stat" href="${contextPath}/u/${mp.id}"><strong>${mp.postCount}</strong><span>Posts</span></a>
                            <a class="vp-stat" href="${contextPath}/u/${mp.id}/followers"><strong data-followers="${mp.id}">${mp.followerCount}</strong><span>Followers</span></a>
                            <a class="vp-stat" href="${contextPath}/u/${mp.id}/following"><strong>${mp.followingCount}</strong><span>Following</span></a>
                        </div>
                    </div>
                </div>
                <div class="vp-card p-3">
                    <div class="vp-card-title mb-2"><i class="bi bi-hdd-stack me-1"></i> Live stack</div>
                    <div class="vp-small">
                        <div class="d-flex justify-content-between py-1"><span class="vp-muted">App server</span><strong><c:out value="${serverName}"/></strong></div>
                        <div class="d-flex justify-content-between align-items-center py-1"><span class="vp-muted">Profile card</span>
                            <c:choose>
                                <c:when test="${myProfile.fromCache}"><span class="vp-source cache"><i class="bi bi-lightning-charge-fill"></i>Memcached</span></c:when>
                                <c:when test="${myProfile.source == 'Memcached Connection Failure !!'}"><span class="vp-source down"><i class="bi bi-x-circle"></i>MySQL, cache down</span></c:when>
                                <c:otherwise><span class="vp-source db"><i class="bi bi-database"></i>MySQL</span></c:otherwise>
                            </c:choose>
                        </div>
                        <div class="d-flex justify-content-between py-1"><span class="vp-muted">Notifications</span><a href="${contextPath}/user/rabbit">via RabbitMQ</a></div>
                        <div class="d-flex justify-content-between py-1"><span class="vp-muted">AI assistant</span><a href="${contextPath}/user/ai">Ollama on ai01</a></div>
                    </div>
                </div>
            </div>
        </aside>

        <%-- Middle: composer and feed --%>
        <section class="col-lg-6 col-md-8">
            <%@ include file="/WEB-INF/views/includes/flash.jspf" %>
            <c:if test="${param.joined != null}">
                <div class="alert alert-primary border-0 shadow-sm" role="status">
                    <i class="bi bi-stars me-1"></i><strong>Welcome to vProfile!</strong> Follow a few people to build your feed, and say hello with your first post.
                </div>
            </c:if>

            <div class="vp-card p-3 vp-composer">
                <form action="${contextPath}/posts?${_csrf.parameterName}=${_csrf.token}" method="post" enctype="multipart/form-data">
                    <input type="hidden" name="returnTo" value="/welcome">
                    <div class="d-flex gap-3">
                        <vp:avatar user="${me}" size="46"/>
                        <div class="flex-grow-1">
                            <textarea class="form-control" id="composer-body" name="body" rows="2" maxlength="1000" data-max="1000" data-counter="#composer-count"
                                      placeholder="What are you working on, ${fn:escapeXml(me.name)}? Tip: mention @vbot to ask the AI."><c:out value="${draft}"/></textarea>
                            <div class="vp-ai-note vp-small d-none" data-ai-note="#composer-body"></div>
                            <div class="vp-preview d-none" data-preview-wrap>
                                <img id="composer-preview" alt="Selected picture">
                                <button type="button" class="btn btn-sm btn-dark rounded-circle position-absolute top-0 start-0 m-2" data-clear-file="#composer-image" aria-label="Remove picture"><i class="bi bi-x-lg"></i></button>
                            </div>
                        </div>
                    </div>
                    <div class="d-flex align-items-center gap-2 border-top mt-2 pt-2">
                        <label class="btn btn-light btn-sm mb-0">
                            <i class="bi bi-image text-success me-1"></i> Photo
                            <input id="composer-image" class="d-none" type="file" name="image" accept="image/jpeg,image/png,image/gif,image/webp" data-preview="#composer-preview">
                        </label>
                        <button type="button" class="btn btn-light btn-sm vp-ai-btn" data-ai="${contextPath}/ai/write" data-ai-target="#composer-body"
                                title="Let the AI on ai01 polish your draft"><i class="bi bi-stars me-1"></i>Improve with AI</button>
                        <span class="flex-grow-1"></span>
                        <div class="d-flex align-items-center gap-3">
                            <span class="vp-muted vp-small" id="composer-count"></span>
                            <button class="btn btn-primary px-4" type="submit">Post</button>
                        </div>
                    </div>
                </form>
            </div>

            <c:if test="${everyone}">
                <div class="vp-muted vp-small text-center my-3"><i class="bi bi-globe2 me-1"></i>You're not following anyone yet, so here's what everyone is posting.</div>
            </c:if>

            <div class="mt-3">
                <c:forEach items="${posts}" var="p">
                    <vp:post post="${p}" returnTo="${returnTo}"/>
                </c:forEach>
                <c:if test="${empty posts}">
                    <div class="vp-card p-5 text-center">
                        <i class="bi bi-cup-hot fs-1 text-primary"></i>
                        <h5 class="mt-3">Nothing here yet</h5>
                        <p class="vp-muted mb-0">Follow some people or write your first post.</p>
                    </div>
                </c:if>
            </div>
            <c:if test="${not empty nextBefore}">
                <div class="text-center my-4"><a class="btn btn-outline-primary px-4" href="${contextPath}/welcome?before=${nextBefore}">Load more posts</a></div>
            </c:if>
        </section>

        <%-- Right: who to follow --%>
        <aside class="col-lg-3 col-md-4 d-none d-md-block">
            <div class="vp-sticky">
                <div class="vp-card p-3">
                    <div class="vp-card-title">Who to follow</div>
                    <c:forEach items="${suggestions}" var="s">
                        <div class="vp-person">
                            <vp:avatar user="${s}" size="42"/>
                            <div class="flex-grow-1 lh-sm overflow-hidden">
                                <a class="vp-name d-block text-truncate" href="${contextPath}/u/${s.id}"><c:out value="${s.name}"/></a>
                                <span class="vp-muted vp-small d-block text-truncate"><c:out value="${s.jobTitle}"/></span>
                            </div>
                            <vp:follow userId="${s.id}" following="${s.followedByMe}" returnTo="${returnTo}" small="true"/>
                        </div>
                    </c:forEach>
                    <c:if test="${empty suggestions}"><p class="vp-muted vp-small mb-0">You follow everyone already!</p></c:if>
                    <a class="d-block mt-3 vp-small fw-semibold" href="${contextPath}/people">See more people</a>
                </div>
                <%@ include file="/WEB-INF/views/includes/footer-links.jspf" %>
            </div>
        </aside>
    </div>
</main>
<%@ include file="/WEB-INF/views/includes/footer.jspf" %>
