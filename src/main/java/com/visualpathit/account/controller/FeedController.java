package com.visualpathit.account.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.visualpathit.account.model.User;
import com.visualpathit.account.service.CurrentUser;
import com.visualpathit.account.service.FollowService;
import com.visualpathit.account.service.ImageService;
import com.visualpathit.account.service.PostService;
import com.visualpathit.account.service.ProfileService;
import com.visualpathit.account.view.PostView;

import jakarta.servlet.http.HttpServletRequest;

/** Home feed and everything you can do to a post. */
@Controller
public class FeedController {

    private static final int SUGGESTIONS = 5;

    @Autowired
    private CurrentUser currentUser;

    @Autowired
    private PostService postService;

    @Autowired
    private FollowService followService;

    @Autowired
    private ProfileService profileService;

    @GetMapping("/welcome")
    public String feed(@RequestParam(value = "before", required = false) final Long before, final Model model) {
        User me = currentUser.require();
        boolean everyone = followService.followingCount(me.getId()) == 0;
        List<PostView> posts = postService.feed(me, before, everyone);
        model.addAttribute("posts", posts);
        model.addAttribute("everyone", everyone);
        model.addAttribute("nextBefore", posts.size() == PostService.PAGE_SIZE ? posts.get(posts.size() - 1).getId() : null);
        model.addAttribute("myProfile", profileService.get(me.getId()));
        model.addAttribute("suggestions", followService.suggestions(me, SUGGESTIONS));
        return "welcome";
    }

    @PostMapping("/posts")
    public String create(@RequestParam(value = "body", required = false) final String body,
                         @RequestParam(value = "image", required = false) final MultipartFile image,
                         @RequestParam(value = "returnTo", required = false) final String returnTo,
                         final RedirectAttributes flash) {
        try {
            postService.create(currentUser.require(), body, image);
            flash.addFlashAttribute("message", "Posted!");
        } catch (PostService.PostException | ImageService.InvalidImageException e) {
            flash.addFlashAttribute("error", e.getMessage());
            flash.addFlashAttribute("draft", body);
        }
        return "redirect:" + Web.safeReturn(returnTo, "/welcome");
    }

    @GetMapping("/posts/{id}")
    public String single(@PathVariable("id") final long id, final Model model) {
        PostView post = postService.single(currentUser.require(), id);
        if (post == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("post", post);
        return "post";
    }

    @PostMapping("/posts/{id}/like")
    public Object like(@PathVariable("id") final long id,
                       @RequestParam(value = "returnTo", required = false) final String returnTo,
                       final HttpServletRequest request, final RedirectAttributes flash) {
        try {
            PostService.LikeResult r = postService.toggleLike(currentUser.require(), id);
            if (Web.wantsJson(request)) {
                return ResponseEntity.ok().header("Content-Type", "application/json")
                        .body("{\"liked\":" + r.liked() + ",\"count\":" + r.count() + "}");
            }
        } catch (PostService.PostException e) {
            if (Web.wantsJson(request)) {
                return ResponseEntity.status(404).header("Content-Type", "application/json").body("{\"error\":\"gone\"}");
            }
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + Web.withoutFragment(Web.safeReturn(returnTo, "/welcome")) + "#post-" + id;
    }

    @PostMapping("/posts/{id}/comments")
    public String comment(@PathVariable("id") final long id,
                          @RequestParam(value = "body", required = false) final String body,
                          @RequestParam(value = "returnTo", required = false) final String returnTo,
                          final RedirectAttributes flash) {
        try {
            postService.comment(currentUser.require(), id, body);
        } catch (PostService.PostException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + Web.withoutFragment(Web.safeReturn(returnTo, "/posts/" + id)) + "#post-" + id;
    }

    @PostMapping("/posts/{id}/delete")
    public String delete(@PathVariable("id") final long id,
                         @RequestParam(value = "returnTo", required = false) final String returnTo,
                         final RedirectAttributes flash) {
        if (postService.delete(currentUser.require(), id)) {
            flash.addFlashAttribute("message", "Post deleted.");
        } else {
            flash.addFlashAttribute("error", "You can only delete your own posts.");
        }
        String back = Web.withoutFragment(Web.safeReturn(returnTo, "/welcome"));
        return "redirect:" + (back.startsWith("/posts/") ? "/welcome" : back);
    }
}
