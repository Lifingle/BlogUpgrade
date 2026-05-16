(function() {
    'use strict';
    var IDLE_TIMEOUT = 3 * 60 * 1000;
    var idleTimer = null;

    var IDLE_EVENTS = [
        'mousemove', 'mousedown', 'keypress', 'keydown',
        'scroll', 'touchstart', 'touchmove', 'click'
    ];

    function redirectToLogin() {
        var xhr = new XMLHttpRequest();
        xhr.open('GET', '/blog/logout', true);
        xhr.onreadystatechange = function() {
            if (xhr.readyState === 4) {
                window.location.href = '/blog/login';
            }
        };
        xhr.send();
    }

    function resetIdleTimer() {
        if (idleTimer) clearTimeout(idleTimer);
        idleTimer = setTimeout(function() {
            redirectToLogin();
        }, IDLE_TIMEOUT);
    }

    function attachEvents() {
        for (var i = 0; i < IDLE_EVENTS.length; i++) {
            document.addEventListener(IDLE_EVENTS[i], resetIdleTimer, { passive: true });
        }
        document.addEventListener('visibilitychange', function() {
            if (!document.hidden) resetIdleTimer();
        });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', function() {
            attachEvents();
            resetIdleTimer();
        });
    } else {
        attachEvents();
        resetIdleTimer();
    }
})();
