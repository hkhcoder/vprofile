package com.visualpathit.account;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.support.RequestContextUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Turns exceptions into friendly pages. Stack traces go to the log, never to the browser. */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final int NOT_FOUND = 404;

    @ExceptionHandler(UserNotFoundException.class)
    public String handleUserNotFound(final UserNotFoundException ex, final HttpServletResponse response) {
        response.setStatus(NOT_FOUND);
        return "error/404";
    }

    /** Picture bigger than the upload limit: go back to the form with a message. */
    @ExceptionHandler({MaxUploadSizeExceededException.class, MultipartException.class})
    public String handleUploadTooBig(final Exception ex, final HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request)
                .put("error", "That picture is too big. The limit is 5 MB.");
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return "redirect:" + (path.startsWith("/settings/") ? "/settings/profile" : "/welcome");
    }

    /** The browser went away mid-download (closed the tab, clicked on): nothing to show, nothing to fix. */
    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void handleClientGone(final AsyncRequestNotUsableException ex, final HttpServletRequest request) {
        LOG.debug("Client disconnected during {}: {}", request.getRequestURI(), ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public String handleOther(final Exception ex, final HttpServletRequest request, final HttpServletResponse response) {
        if (ex instanceof ErrorResponse er) {
            // 404 for unknown pages, 405 for wrong method, ...: not a server error
            response.setStatus(er.getStatusCode().value());
            return er.getStatusCode().value() == NOT_FOUND ? "error/404" : "error/500";
        }
        LOG.error("Error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        return "error/500";
    }
}
