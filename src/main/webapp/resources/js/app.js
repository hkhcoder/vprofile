/* vProfile: like, follow, image previews and the AI buttons without reloading the page.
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

  // AI buttons: send the text (or the profile fields) to the app, which asks Ollama on ai01.
  // The answer replaces the text; "Undo" brings the original back.
  document.querySelectorAll('[data-ai]').forEach(function (btn) {
    var target = document.querySelector(btn.getAttribute('data-ai-target'));
    var note = document.querySelector('[data-ai-note="' + btn.getAttribute('data-ai-target') + '"]');
    var label = btn.innerHTML;
    function say(html, isError) {
      if (!note) { return; }
      note.innerHTML = html;
      note.classList.remove('d-none');
      note.classList.toggle('text-danger', !!isError);
    }
    btn.addEventListener('click', function () {
      if (!target) { return; }
      var data = new URLSearchParams();
      var fields = btn.getAttribute('data-ai-fields');
      if (fields) {
        fields.split(',').forEach(function (name) {
          var el = document.querySelector('[name="' + name + '"]');
          if (el) { data.append(name, el.value); }
        });
      } else {
        if (!target.value.trim()) { say('Write a few words first, then let the AI polish them.', true); target.focus(); return; }
        data.append('text', target.value);
      }
      var headers = { 'Accept': 'application/json', 'Content-Type': 'application/x-www-form-urlencoded' };
      if (tokenMeta && headerMeta) { headers[headerMeta.content] = tokenMeta.content; }
      var started = Date.now();
      btn.disabled = true;
      btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Thinking...';
      say('The AI model on ai01 is writing. On a CPU this can take 10 to 30 seconds.');
      fetch(btn.getAttribute('data-ai'), { method: 'POST', headers: headers, body: data, credentials: 'same-origin' })
        .then(function (r) { return r.json().catch(function () { return { error: 'The AI request failed (HTTP ' + r.status + ').' }; }); })
        .then(function (d) {
          if (d.error) { say('<i class="bi bi-exclamation-triangle me-1"></i>' + escapeHtml(d.error), true); return; }
          var before = target.value;
          target.value = d.text;
          target.dispatchEvent(new Event('input'));
          fit(target);
          var secs = ((Date.now() - started) / 1000).toFixed(1);
          say('<i class="bi bi-stars me-1"></i>Written by AI in ' + secs + ' s. Edit it as you like. ' +
              '<a href="#" data-ai-undo>Undo</a>');
          var undo = note.querySelector('[data-ai-undo]');
          undo.addEventListener('click', function (e) {
            e.preventDefault();
            target.value = before;
            target.dispatchEvent(new Event('input'));
            note.classList.add('d-none');
          });
        })
        .catch(function () { say('Could not reach the server. Try again.', true); })
        .finally(function () { btn.disabled = false; btn.innerHTML = label; });
    });
  });

  // grow a textarea so the AI's (often longer) text is all visible
  function fit(ta) {
    ta.style.height = 'auto';
    ta.style.height = (ta.scrollHeight + 2) + 'px';
  }

  function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  }

  // "Comment" button focuses the comment box of that post
  document.querySelectorAll('[data-focus]').forEach(function (btn) {
    btn.addEventListener('click', function (e) {
      var target = document.querySelector(btn.getAttribute('data-focus'));
      if (target) { e.preventDefault(); target.focus(); }
    });
  });
})();
