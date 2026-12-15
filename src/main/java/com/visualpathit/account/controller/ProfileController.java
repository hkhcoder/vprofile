package com.visualpathit.account.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.visualpathit.account.UserNotFoundException;
import com.visualpathit.account.model.User;
import com.visualpathit.account.service.CurrentUser;
import com.visualpathit.account.service.FollowService;
import com.visualpathit.account.service.ImageService;
import com.visualpathit.account.service.PostService;
import com.visualpathit.account.service.ProfileService;
import com.visualpathit.account.service.UserService;
import com.visualpathit.account.validator.ProfileValidator;

import jakarta.servlet.http.HttpServletRequest;

/** Profile pages, follow button and "Edit profile". */
@Controller
public class ProfileController {

    private static final int PHOTOS = 9;

    @Autowired
    private CurrentUser currentUser;

    @Autowired
    private ProfileService profileService;

    @Autowired
    private PostService postService;

    @Autowired
    private FollowService followService;

    @Autowired
    private UserService userService;

    @Autowired
    private ImageService imageService;

    @GetMapping("/u/{id}")
    public String profile(@PathVariable("id") final long id,
                          @RequestParam(value = "before", required = false) final Long before, final Model model) {
        User me = currentUser.require();
        ProfileService.Lookup lookup = profileService.get(id);
        if (lookup == null) {
            throw new UserNotFoundException("No user with id " + id);
        }
        var posts = postService.byAuthor(me, id, before);
        model.addAttribute("lookup", lookup);
        model.addAttribute("profile", lookup.getProfile());
        model.addAttribute("isMe", me.getId() == id);
        model.addAttribute("following", me.getId() != id && followService.isFollowing(me.getId(), id));
        model.addAttribute("posts", posts);
        model.addAttribute("nextBefore", posts.size() == PostService.PAGE_SIZE ? posts.get(posts.size() - 1).getId() : null);
        model.addAttribute("photos", postService.photoIds(id, PHOTOS));
        return "profile";
    }

    @GetMapping("/u/{id}/followers")
    public String followers(@PathVariable("id") final long id, final Model model) {
        ProfileService.Lookup lookup = requireProfile(id);
        model.addAttribute("title", lookup.getProfile().getName() + "'s followers");
        model.addAttribute("people", followService.followers(currentUser.require(), id));
        model.addAttribute("emptyText", "No followers yet.");
        return "people";
    }

    @GetMapping("/u/{id}/following")
    public String following(@PathVariable("id") final long id, final Model model) {
        ProfileService.Lookup lookup = requireProfile(id);
        model.addAttribute("title", "People " + lookup.getProfile().getName() + " follows");
        model.addAttribute("people", followService.following(currentUser.require(), id));
        model.addAttribute("emptyText", "Not following anyone yet.");
        return "people";
    }

    @PostMapping("/u/{id}/follow")
    public Object follow(@PathVariable("id") final long id,
                         @RequestParam(value = "returnTo", required = false) final String returnTo,
                         final HttpServletRequest request, final RedirectAttributes flash) {
        try {
            FollowService.FollowResult r = followService.toggle(currentUser.require(), id);
            if (Web.wantsJson(request)) {
                return ResponseEntity.ok().header("Content-Type", "application/json")
                        .body("{\"following\":" + r.following() + ",\"followers\":" + r.followers() + "}");
            }
        } catch (PostService.PostException e) {
            if (Web.wantsJson(request)) {
                return ResponseEntity.badRequest().header("Content-Type", "application/json").body("{\"error\":\"no\"}");
            }
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + Web.safeReturn(returnTo, "/u/" + id);
    }

    @GetMapping("/settings/profile")
    public String editForm(final Model model) {
        model.addAttribute("form", currentUser.require());
        return "editProfile";
    }

    @PostMapping("/settings/profile")
    public String edit(@RequestParam(value = "displayName", required = false) final String displayName,
                       @RequestParam(value = "userEmail", required = false) final String userEmail,
                       @RequestParam(value = "jobTitle", required = false) final String jobTitle,
                       @RequestParam(value = "location", required = false) final String location,
                       @RequestParam(value = "bio", required = false) final String bio,
                       @RequestParam(value = "skills", required = false) final String skills,
                       @RequestParam(value = "avatar", required = false) final MultipartFile avatar,
                       @RequestParam(value = "cover", required = false) final MultipartFile cover,
                       final Model model, final RedirectAttributes flash) {
        User me = currentUser.require();
        User form = new User();
        form.setDisplayName(clean(displayName));
        form.setUserEmail(clean(userEmail));
        form.setJobTitle(clean(jobTitle));
        form.setLocation(clean(location));
        form.setBio(clean(bio));
        form.setSkills(clean(skills));
        String problem = ProfileValidator.check(form);
        if (problem != null) {
            form.setId(me.getId());
            form.setUsername(me.getUsername());
            form.setAvatarImageId(me.getAvatarImageId());
            form.setCoverImageId(me.getCoverImageId());
            model.addAttribute("form", form);
            model.addAttribute("error", problem);
            return "editProfile";
        }
        try {
            Long avatarId = imageService.store(avatar, me.getId(), ImageService.Kind.AVATAR);
            Long coverId = imageService.store(cover, me.getId(), ImageService.Kind.COVER);
            if (avatarId != null) {
                me.setAvatarImageId(avatarId);
            }
            if (coverId != null) {
                me.setCoverImageId(coverId);
            }
        } catch (ImageService.InvalidImageException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/settings/profile";
        }
        me.setDisplayName(form.getDisplayName());
        me.setUserEmail(form.getUserEmail());
        me.setJobTitle(form.getJobTitle());
        me.setLocation(form.getLocation());
        me.setBio(form.getBio());
        me.setSkills(form.getSkills());
        userService.update(me);
        profileService.evict(me.getId());
        flash.addFlashAttribute("message", "Profile updated.");
        return "redirect:/u/" + me.getId();
    }

    /** Old v2 URLs for changing the photo and profile. */
    @GetMapping({"/upload", "/user/{username}"})
    public String oldEditUrls() {
        return "redirect:/settings/profile";
    }

    private ProfileService.Lookup requireProfile(final long id) {
        ProfileService.Lookup lookup = profileService.get(id);
        if (lookup == null) {
            throw new UserNotFoundException("No user with id " + id);
        }
        return lookup;
    }

    private static String clean(final String s) {
        if (s == null) {
            return null;
        }
        String t = s.strip();
        return t.isEmpty() ? null : t;
    }
}
