<%@ tag description="One post card: author, text, picture, like/comment buttons and comments" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="vp" tagdir="/WEB-INF/tags" %>
<%@ attribute name="post" required="true" type="com.visualpathit.account.view.PostView" %>
<%@ attribute name="returnTo" required="true" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<article class="vp-card vp-post" id="post-${post.id}">
    <div class="vp-post-head">
        <vp:avatar user="${post.author}" size="46"/>
        <div class="flex-grow-1 lh-sm">
            <a class="vp-name" href="${ctx}/u/${post.author.id}"><c:out value="${post.author.name}"/></a><c:if test="${post.author.username == 'vbot'}"> <span class="vp-bot-badge" title="AI assistant"><i class="bi bi-stars"></i>AI</span></c:if>
            <div class="vp-muted vp-small">
                <c:if test="${not empty post.author.jobTitle}"><c:out value="${post.author.jobTitle}"/> · </c:if>
                <a class="vp-muted" href="${ctx}/posts/${post.id}">${post.timeAgo}</a>
            </div>
        </div>
        <c:if test="${post.mine}">
            <div class="dropdown">
                <button class="btn btn-sm btn-light rounded-circle" data-bs-toggle="dropdown" aria-label="Post options"><i class="bi bi-three-dots"></i></button>
                <ul class="dropdown-menu dropdown-menu-end shadow border-0">
                    <li>
                        <form action="${ctx}/posts/${post.id}/delete" method="post" class="m-0" data-confirm="Delete this post?">
                            <vp:csrf/>
                            <input type="hidden" name="returnTo" value="<c:out value='${returnTo}'/>">
                            <button class="dropdown-item text-danger"><i class="bi bi-trash3 me-2"></i>Delete post</button>
                        </form>
                    </li>
                </ul>
            </div>
        </c:if>
    </div>

    <c:if test="${not empty post.body}">
        <div class="vp-post-body"><c:out value="${post.body}"/></div>
    </c:if>
    <c:if test="${empty post.body}"><div class="mb-2"></div></c:if>

    <c:if test="${not empty post.imageId}">
        <a class="vp-post-img" href="${ctx}/posts/${post.id}">
            <img src="${ctx}/img/${post.imageId}" alt="Picture shared by <c:out value='${post.author.name}'/>" loading="lazy">
        </a>
    </c:if>

    <div class="vp-stats">
        <span><i class="bi bi-heart-fill text-danger"></i> <span data-like-count="${post.id}">${post.likeCount}</span></span>
        <a class="vp-muted" href="${ctx}/posts/${post.id}">${post.commentCount} comment${post.commentCount == 1 ? '' : 's'}</a>
    </div>

    <div class="vp-actions">
        <form action="${ctx}/posts/${post.id}/like" method="post" data-like="${post.id}">
            <vp:csrf/>
            <input type="hidden" name="returnTo" value="<c:out value='${returnTo}'/>">
            <button type="submit" class="vp-action ${post.likedByMe ? 'liked' : ''}" aria-pressed="${post.likedByMe}">
                <i class="bi ${post.likedByMe ? 'bi-heart-fill' : 'bi-heart'}"></i> Like
            </button>
        </form>
        <div><a class="vp-action" href="${ctx}/posts/${post.id}#comment-${post.id}" data-focus="#comment-${post.id}"><i class="bi bi-chat"></i> Comment</a></div>
    </div>

    <div class="vp-comments">
        <c:if test="${post.moreComments}">
            <a class="vp-muted vp-small fw-semibold d-block mb-2" href="${ctx}/posts/${post.id}">View all ${post.commentCount} comments</a>
        </c:if>
        <c:forEach items="${post.comments}" var="cm">
            <div class="vp-comment">
                <vp:avatar user="${cm.author}" size="32"/>
                <div>
                    <div class="vp-bubble">
                        <a class="vp-name" href="${ctx}/u/${cm.author.id}"><c:out value="${cm.author.name}"/></a><c:if test="${cm.author.username == 'vbot'}"> <span class="vp-bot-badge" title="AI assistant"><i class="bi bi-stars"></i>AI</span></c:if>
                        <p><c:out value="${cm.body}"/></p>
                    </div>
                    <div class="vp-muted ms-2" style="font-size:.75rem">${cm.timeAgo}</div>
                </div>
            </div>
        </c:forEach>
        <form class="vp-comment-form d-flex gap-2 align-items-center" action="${ctx}/posts/${post.id}/comments" method="post">
            <vp:csrf/>
            <input type="hidden" name="returnTo" value="<c:out value='${returnTo}'/>">
            <input class="form-control form-control-sm py-2 px-3" id="comment-${post.id}" name="body" maxlength="500" placeholder="Write a comment…" required autocomplete="off">
            <button class="btn btn-sm btn-primary rounded-circle" type="submit" aria-label="Send comment"><i class="bi bi-send-fill"></i></button>
        </form>
    </div>
</article>
