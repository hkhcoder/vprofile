<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="Edit profile"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<%@ include file="/WEB-INF/views/includes/nav.jspf" %>
<main class="container py-4" style="max-width:780px">
    <h1 class="h3 fw-bold mb-3">Edit profile</h1>
    <%@ include file="/WEB-INF/views/includes/flash.jspf" %>

    <form action="${contextPath}/settings/profile?${_csrf.parameterName}=${_csrf.token}" method="post" enctype="multipart/form-data">
        <div class="vp-card overflow-hidden">
            <div class="vp-cover" id="cover-preview" style="<c:if test="${not empty form.coverImageId}">background-image:url(${contextPath}/img/${form.coverImageId})</c:if>">
                <label class="btn btn-light btn-sm m-3 shadow-sm"><i class="bi bi-camera me-1"></i>Change cover
                    <input class="d-none" type="file" name="cover" accept="image/jpeg,image/png,image/gif,image/webp" data-preview="#cover-preview">
                </label>
            </div>
            <div class="vp-profile-head d-flex align-items-end gap-3">
                <div class="vp-profile-avatar position-relative">
                    <c:choose>
                        <c:when test="${not empty form.avatarImageId}"><span class="vp-avatar vp-ring" style="width:132px;height:132px"><img id="avatar-preview" src="${contextPath}/img/${form.avatarImageId}" alt=""></span></c:when>
                        <c:otherwise><span class="vp-avatar vp-ring vp-c${me.colorIndex}" style="width:132px;height:132px"><img id="avatar-preview" alt="" style="background:transparent"></span></c:otherwise>
                    </c:choose>
                </div>
                <label class="btn btn-outline-primary btn-sm mb-2"><i class="bi bi-camera me-1"></i>Change photo
                    <input class="d-none" type="file" name="avatar" accept="image/jpeg,image/png,image/gif,image/webp" data-preview="#avatar-preview">
                </label>
            </div>
        </div>

        <div class="vp-card p-4">
            <div class="row g-3">
                <div class="col-md-6">
                    <label class="form-label fw-semibold" for="displayName">Name</label>
                    <input class="form-control" id="displayName" name="displayName" maxlength="60" value="<c:out value='${form.displayName}'/>">
                </div>
                <div class="col-md-6">
                    <label class="form-label fw-semibold" for="userEmail">Email</label>
                    <input class="form-control" id="userEmail" name="userEmail" type="email" maxlength="120" value="<c:out value='${form.userEmail}'/>">
                </div>
                <div class="col-md-6">
                    <label class="form-label fw-semibold" for="jobTitle">Job title</label>
                    <input class="form-control" id="jobTitle" name="jobTitle" maxlength="80" placeholder="e.g. DevOps Engineer at Acme" value="<c:out value='${form.jobTitle}'/>">
                </div>
                <div class="col-md-6">
                    <label class="form-label fw-semibold" for="location">Location</label>
                    <input class="form-control" id="location" name="location" maxlength="80" placeholder="e.g. Pune, India" value="<c:out value='${form.location}'/>">
                </div>
                <div class="col-12">
                    <label class="form-label fw-semibold d-flex justify-content-between" for="bio">Bio <span class="vp-muted fw-normal vp-small" id="bio-count"></span></label>
                    <textarea class="form-control" id="bio" name="bio" rows="3" maxlength="280" data-max="280" data-counter="#bio-count"><c:out value="${form.bio}"/></textarea>
                    <div class="vp-ai-note vp-small d-none" data-ai-note="#bio"></div>
                    <button type="button" class="btn btn-light btn-sm vp-ai-btn mt-2" data-ai="${contextPath}/ai/bio" data-ai-target="#bio"
                            data-ai-fields="jobTitle,skills,location" title="Write a bio from your job title and skills">
                        <i class="bi bi-stars me-1"></i>Suggest a bio with AI</button>
                </div>
                <div class="col-12">
                    <label class="form-label fw-semibold" for="skills">Skills <span class="vp-muted fw-normal vp-small">(comma separated)</span></label>
                    <input class="form-control" id="skills" name="skills" maxlength="200" placeholder="Docker, Kubernetes, Jenkins, AWS" value="<c:out value='${form.skills}'/>">
                </div>
            </div>
            <p class="vp-muted vp-small mt-3 mb-0"><i class="bi bi-info-circle me-1"></i>Pictures: JPEG, PNG, GIF or WebP, up to 5 MB. They are stored in MySQL.</p>
        </div>

        <div class="d-flex justify-content-end gap-2 mt-3">
            <a class="btn btn-light" href="${contextPath}/u/${me.id}">Cancel</a>
            <button class="btn btn-primary px-4" type="submit">Save changes</button>
        </div>
    </form>
</main>
<%@ include file="/WEB-INF/views/includes/footer.jspf" %>
