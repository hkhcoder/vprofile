<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/includes/taglibs.jspf" %>
<c:set var="pageTitle" value="Create account"/>
<%@ include file="/WEB-INF/views/includes/head.jspf" %>
<body>
<div class="vp-auth">
    <section class="vp-auth-hero">
        <div class="vp-blob" style="width:420px;height:420px;right:-120px;top:-140px"></div>
        <div class="vp-blob" style="width:260px;height:260px;left:-80px;bottom:-60px"></div>
        <div class="position-relative">
            <div class="d-flex align-items-center gap-2 mb-5">
                <img src="${contextPath}/resources/img/logo.svg" width="44" height="44" alt="">
                <span class="fs-3 fw-bold">vProfile</span>
            </div>
            <h1 class="mb-3">Join the community.</h1>
            <p class="mb-4">Share your DevOps journey: pipelines, clusters, outages and coffee. Follow people, like posts, and learn from each other.</p>
            <ul class="list-unstyled fs-5">
                <li class="mb-2"><i class="bi bi-check-circle-fill me-2"></i>Post updates with pictures</li>
                <li class="mb-2"><i class="bi bi-check-circle-fill me-2"></i>Follow engineers and get a personal feed</li>
                <li class="mb-2"><i class="bi bi-check-circle-fill me-2"></i>Likes, comments and notifications</li>
            </ul>
        </div>
    </section>

    <section class="vp-auth-form">
        <div class="inner">
            <h2 class="fw-bold mb-1">Create your account</h2>
            <p class="vp-muted mb-4">It takes less than a minute.</p>

            <form:form method="POST" modelAttribute="userForm" action="${contextPath}/registration" novalidate="novalidate">
                <vp:csrf/>
                <spring:bind path="displayName">
                    <div class="mb-3">
                        <label class="form-label fw-semibold" for="displayName">Your name</label>
                        <form:input path="displayName" id="displayName" cssClass="form-control ${status.error ? 'is-invalid' : ''}" placeholder="e.g. Priya Sharma" maxlength="60" autofocus="true"/>
                        <form:errors path="displayName" cssClass="invalid-feedback d-block"/>
                    </div>
                </spring:bind>
                <spring:bind path="username">
                    <div class="mb-3">
                        <label class="form-label fw-semibold" for="username">Username</label>
                        <form:input path="username" id="username" cssClass="form-control ${status.error ? 'is-invalid' : ''}" placeholder="6-32 letters, numbers, . _ -" autocomplete="username"/>
                        <form:errors path="username" cssClass="invalid-feedback d-block"/>
                    </div>
                </spring:bind>
                <spring:bind path="userEmail">
                    <div class="mb-3">
                        <label class="form-label fw-semibold" for="userEmail">Email <span class="vp-muted fw-normal">(optional)</span></label>
                        <form:input path="userEmail" id="userEmail" type="email" cssClass="form-control ${status.error ? 'is-invalid' : ''}" autocomplete="email"/>
                        <form:errors path="userEmail" cssClass="invalid-feedback d-block"/>
                    </div>
                </spring:bind>
                <div class="row g-2 mb-4">
                    <spring:bind path="password">
                        <div class="col-sm-6">
                            <label class="form-label fw-semibold" for="password">Password</label>
                            <form:password path="password" id="password" cssClass="form-control ${status.error ? 'is-invalid' : ''}" autocomplete="new-password"/>
                            <form:errors path="password" cssClass="invalid-feedback d-block"/>
                        </div>
                    </spring:bind>
                    <spring:bind path="passwordConfirm">
                        <div class="col-sm-6">
                            <label class="form-label fw-semibold" for="passwordConfirm">Confirm password</label>
                            <form:password path="passwordConfirm" id="passwordConfirm" cssClass="form-control ${status.error ? 'is-invalid' : ''}" autocomplete="new-password"/>
                            <form:errors path="passwordConfirm" cssClass="invalid-feedback d-block"/>
                        </div>
                    </spring:bind>
                </div>
                <button class="btn btn-gradient w-100 py-2 fs-5" type="submit">Create account</button>
            </form:form>

            <p class="text-center mt-4 mb-0">Already have an account? <a class="fw-semibold" href="${contextPath}/login">Log in</a></p>
        </div>
    </section>
</div>
</body>
</html>
