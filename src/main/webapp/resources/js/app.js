/* vProfile: like, follow and image previews without reloading the page.
   Every button is a normal HTML form, so the site also works with JavaScript off. */
(function () {
  'use strict';
  var tokenMeta = document.querySelector('meta[name="_csrf"]');
  var headerMeta = document.querySelector('meta[name="_csrf_header"]');
  var MAX_BYTES = 5 * 1024 * 1024;

  function postJson(url) {
    var headers = { 'Accept': 'application/json' };
    if (tokenMeta && headerMeta) { headers[headerMeta.content] = tokenMeta.content; }
    return fetch(url, { method: 'POST', headers: headers, credentials: 'same-origin' })
      .then(function (r) { if (!r.ok) { throw new Error('HTTP ' + r.status); } return r.json(); });
  }

  document.addEventListener('submit', function (e) {
    var form = e.target;

    if (form.hasAttribute('data-confirm') && !window.confirm(form.getAttribute('data-confirm'))) {
      e.preventDefault();
      return;
    }

    if (form.hasAttribute('data-like')) {
      e.preventDefault();
      var btn = form.querySelector('button');
      btn.disabled = true;
      postJson(form.action).then(function (d) {
        btn.classList.toggle('liked', d.liked);
        btn.setAttribute('aria-pressed', d.liked);
        btn.querySelector('i').className = d.liked ? 'bi bi-heart-fill' : 'bi bi-heart';
        var count = document.querySelector('[data-like-count="' + form.getAttribute('data-like') + '"]');
        if (count) { count.textContent = d.count; }
      }).catch(function () { form.submit(); })
        .finally(function () { btn.disabled = false; });
    }

    if (form.hasAttribute('data-follow')) {
      e.preventDefault();
      var userId = form.getAttribute('data-follow');
      postJson(form.action).then(function (d) {
        document.querySelectorAll('form[data-follow="' + userId + '"] button').forEach(function (b) {
          b.className = b.className.replace(/btn-(outline-)?(primary|secondary)/g, '') +
            (d.following ? ' btn-outline-secondary' : ' btn-primary');
          b.innerHTML = d.following ? '<i class="bi bi-check2"></i> Following' : '<i class="bi bi-person-plus"></i> Follow';
        });
        document.querySelectorAll('[data-followers="' + userId + '"]').forEach(function (el) { el.textContent = d.followers; });
      }).catch(function () { form.submit(); });
    }
  });

  // Picture inputs: refuse files over 5 MB and show a preview
  document.querySelectorAll('input[type=file][data-preview]').forEach(function (input) {
    input.addEventListener('change', function () {
      var file = input.files && input.files[0];
      var target = document.querySelector(input.getAttribute('data-preview'));
      if (file && file.size > MAX_BYTES) {
        window.alert('That picture is too big. The limit is 5 MB.');
        input.value = '';
        return;
      }
      if (target && file) {
        var url = URL.createObjectURL(file);
        if (target.tagName === 'IMG') { target.src = url; } else { target.style.backgroundImage = 'url(' + url + ')'; }
        var wrap = target.closest('[data-preview-wrap]');
        if (wrap) { wrap.classList.remove('d-none'); }
      }
    });
  });

  document.querySelectorAll('[data-clear-file]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      var input = document.querySelector(btn.getAttribute('data-clear-file'));
      if (input) { input.value = ''; }
      var wrap = btn.closest('[data-preview-wrap]');
      if (wrap) { wrap.classList.add('d-none'); }
    });
  });

  // Character counters for textareas with data-max
  document.querySelectorAll('textarea[data-max]').forEach(function (ta) {
    var out = document.querySelector(ta.getAttribute('data-counter'));
    var max = parseInt(ta.getAttribute('data-max'), 10);
    function update() { if (out) { out.textContent = (max - ta.value.length); out.classList.toggle('text-danger', ta.value.length > max); } }
    ta.addEventListener('input', update);
    update();
  });

  // "Comment" button focuses the comment box of that post
  document.querySelectorAll('[data-focus]').forEach(function (btn) {
    btn.addEventListener('click', function (e) {
      var target = document.querySelector(btn.getAttribute('data-focus'));
      if (target) { e.preventDefault(); target.focus(); }
    });
  });
})();
