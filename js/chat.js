(function () {
  'use strict';

  /* ─── Styles ─────────────────────────────────────────────────────────── */
  var CSS = `
    :root {
      --primary: #3f4a3c;
      --accent:  #b86b4b;
    }

    /* Bubble button */
    #furnora-chat-bubble {
      position: fixed;
      bottom: 28px;
      right: 28px;
      z-index: 9000;
      width: 56px;
      height: 56px;
      border-radius: 50%;
      background: var(--primary, #3f4a3c);
      color: #fff;
      border: none;
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 22px;
      box-shadow: 0 4px 18px rgba(0,0,0,0.22);
      transition: transform 0.2s, box-shadow 0.2s;
    }
    #furnora-chat-bubble:hover {
      transform: scale(1.08);
      box-shadow: 0 6px 24px rgba(0,0,0,0.28);
    }

    /* Notification badge */
    #furnora-chat-badge {
      position: absolute;
      top: -4px;
      right: -4px;
      background: var(--accent, #b86b4b);
      color: #fff;
      border-radius: 50%;
      width: 20px;
      height: 20px;
      font-size: 11px;
      font-weight: 700;
      display: flex;
      align-items: center;
      justify-content: center;
      animation: furnora-pop 0.3s ease;
    }
    @keyframes furnora-pop {
      from { transform: scale(0); }
      to   { transform: scale(1); }
    }

    /* Panel */
    #furnora-chat-panel {
      position: fixed;
      bottom: 96px;
      right: 28px;
      z-index: 9000;
      width: 360px;
      height: 520px;
      background: #fff;
      border-radius: 16px;
      box-shadow: 0 8px 40px rgba(0,0,0,0.18);
      display: flex;
      flex-direction: column;
      overflow: hidden;
      transform: translateY(20px) scale(0.96);
      opacity: 0;
      pointer-events: none;
      transition: transform 0.25s cubic-bezier(0.34,1.56,0.64,1), opacity 0.2s ease;
    }
    #furnora-chat-panel.chat-open {
      transform: translateY(0) scale(1);
      opacity: 1;
      pointer-events: all;
    }

    /* Header */
    .furnora-chat-header {
      background: var(--primary, #3f4a3c);
      color: #fff;
      padding: 14px 18px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-shrink: 0;
    }
    .furnora-chat-header h2 {
      margin: 0;
      font-size: 15px;
      font-weight: 700;
      letter-spacing: 0.01em;
    }
    .furnora-chat-close {
      background: none;
      border: none;
      color: rgba(255,255,255,0.8);
      font-size: 18px;
      cursor: pointer;
      line-height: 1;
      padding: 2px 4px;
      transition: color 0.15s;
    }
    .furnora-chat-close:hover { color: #fff; }

    /* Steps wrapper */
    .furnora-steps {
      flex: 1;
      overflow: hidden;
      display: flex;
      flex-direction: column;
    }

    /* Step 1 – info form */
    #furnora-step-info {
      padding: 24px 20px;
      display: flex;
      flex-direction: column;
      gap: 14px;
    }
    #furnora-step-info p {
      margin: 0 0 4px;
      font-size: 13.5px;
      color: #555;
      line-height: 1.5;
    }
    #furnora-step-info input {
      width: 100%;
      padding: 10px 13px;
      border: 1px solid #ddd;
      border-radius: 8px;
      font-size: 14px;
      outline: none;
      transition: border-color 0.2s;
      font-family: inherit;
    }
    #furnora-step-info input:focus { border-color: var(--primary, #3f4a3c); }
    #furnora-step-info input.input-error { border-color: #e74c3c; }
    .furnora-btn-start {
      background: var(--primary, #3f4a3c);
      color: #fff;
      border: none;
      border-radius: 8px;
      padding: 11px;
      font-size: 14px;
      font-weight: 600;
      cursor: pointer;
      transition: opacity 0.2s;
      font-family: inherit;
    }
    .furnora-btn-start:hover { opacity: 0.88; }

    /* Step 2 – chat */
    #furnora-step-chat {
      display: flex;
      flex-direction: column;
      flex: 1;
      overflow: hidden;
    }
    .furnora-agent-bar {
      background: #f5f3ef;
      padding: 9px 16px;
      font-size: 12.5px;
      color: var(--primary, #3f4a3c);
      font-weight: 600;
      border-bottom: 1px solid #ece9e4;
      flex-shrink: 0;
    }
    .furnora-agent-bar span { font-weight: 400; color: #666; }
    .furnora-messages {
      flex: 1;
      overflow-y: auto;
      padding: 14px 14px 8px;
      display: flex;
      flex-direction: column;
      gap: 10px;
      scroll-behavior: smooth;
    }
    .furnora-msg {
      max-width: 82%;
      padding: 9px 12px;
      border-radius: 12px;
      font-size: 13.5px;
      line-height: 1.5;
      word-break: break-word;
    }
    .furnora-msg.agent {
      align-self: flex-start;
      background: #f0ede8;
      color: #2c2c2c;
      border-bottom-left-radius: 4px;
    }
    .furnora-msg.user {
      align-self: flex-end;
      background: var(--primary, #3f4a3c);
      color: #fff;
      border-bottom-right-radius: 4px;
    }
    .furnora-typing {
      align-self: flex-start;
      background: #f0ede8;
      border-radius: 12px;
      border-bottom-left-radius: 4px;
      padding: 10px 14px;
      display: flex;
      gap: 4px;
      align-items: center;
    }
    .furnora-typing span {
      width: 7px; height: 7px;
      border-radius: 50%;
      background: #aaa;
      display: inline-block;
      animation: furnora-bounce 1.1s infinite;
    }
    .furnora-typing span:nth-child(2) { animation-delay: 0.18s; }
    .furnora-typing span:nth-child(3) { animation-delay: 0.36s; }
    @keyframes furnora-bounce {
      0%, 80%, 100% { transform: translateY(0); }
      40%            { transform: translateY(-6px); }
    }
    .furnora-input-row {
      display: flex;
      gap: 8px;
      padding: 10px 12px;
      border-top: 1px solid #ece9e4;
      flex-shrink: 0;
    }
    .furnora-input-row input {
      flex: 1;
      border: 1px solid #ddd;
      border-radius: 8px;
      padding: 9px 12px;
      font-size: 13.5px;
      outline: none;
      transition: border-color 0.2s;
      font-family: inherit;
    }
    .furnora-input-row input:focus { border-color: var(--primary, #3f4a3c); }
    .furnora-btn-send {
      background: var(--primary, #3f4a3c);
      color: #fff;
      border: none;
      border-radius: 8px;
      width: 38px;
      height: 38px;
      font-size: 15px;
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      transition: opacity 0.2s;
      flex-shrink: 0;
    }
    .furnora-btn-send:hover { opacity: 0.85; }
    .furnora-btn-end {
      margin: 0 12px 10px;
      background: none;
      border: 1px solid #ccc;
      border-radius: 8px;
      padding: 8px;
      font-size: 12.5px;
      color: #888;
      cursor: pointer;
      transition: border-color 0.2s, color 0.2s;
      font-family: inherit;
      flex-shrink: 0;
    }
    .furnora-btn-end:hover { border-color: #e74c3c; color: #e74c3c; }

    /* Step 3 – ended */
    #furnora-step-ended {
      flex: 1;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 16px;
      padding: 28px 24px;
      text-align: center;
    }
    #furnora-step-ended i {
      font-size: 40px;
      color: var(--primary, #3f4a3c);
    }
    #furnora-step-ended p {
      font-size: 15px;
      color: #333;
      margin: 0;
      line-height: 1.6;
    }
    .furnora-btn-restart {
      background: var(--primary, #3f4a3c);
      color: #fff;
      border: none;
      border-radius: 8px;
      padding: 11px 24px;
      font-size: 14px;
      font-weight: 600;
      cursor: pointer;
      transition: opacity 0.2s;
      font-family: inherit;
    }
    .furnora-btn-restart:hover { opacity: 0.88; }

    /* Responsive */
    @media (max-width: 420px) {
      #furnora-chat-panel {
        width: calc(100vw - 24px);
        right: 12px;
        bottom: 86px;
      }
    }
  `;

  /* ─── Auto-reply pool ────────────────────────────────────────────────── */
  var REPLIES = [
    'Tôi hiểu rồi, để tôi kiểm tra thêm cho bạn.',
    'Vui lòng cho tôi biết thêm về yêu cầu của bạn.',
    'Sản phẩm này đang còn hàng và có thể lắp đặt trong tuần này!',
    'Bạn có thể ghé cửa hàng hoặc đặt hàng trực tiếp trên website ạ.'
  ];

  /* ─── State ──────────────────────────────────────────────────────────── */
  var isOpen      = false;
  var currentStep = 'info'; // 'info' | 'chat' | 'ended'
  var isBotTyping = false;

  /* ─── DOM refs (populated in init) ──────────────────────────────────── */
  var bubble, badge, panel;
  var stepInfo, stepChat, stepEnded;
  var inputName, inputPhone;
  var messages, msgInput, typingEl;

  /* ─── Helpers ────────────────────────────────────────────────────────── */
  function injectStyle() {
    var s = document.createElement('style');
    s.textContent = CSS;
    document.head.appendChild(s);
  }

  function showStep(name) {
    currentStep = name;
    stepInfo.style.display  = name === 'info'  ? 'flex'   : 'none';
    stepChat.style.display  = name === 'chat'  ? 'flex'   : 'none';
    stepEnded.style.display = name === 'ended' ? 'flex'   : 'none';
  }

  function scrollBottom() {
    messages.scrollTop = messages.scrollHeight;
  }

  function addMessage(text, role) {
    var div = document.createElement('div');
    div.className = 'furnora-msg ' + role;
    div.textContent = text;
    messages.appendChild(div);
    scrollBottom();
  }

  function showTyping() {
    if (typingEl) return;
    typingEl = document.createElement('div');
    typingEl.className = 'furnora-typing';
    typingEl.innerHTML = '<span></span><span></span><span></span>';
    messages.appendChild(typingEl);
    scrollBottom();
  }

  function hideTyping() {
    if (typingEl) {
      typingEl.parentNode && typingEl.parentNode.removeChild(typingEl);
      typingEl = null;
    }
  }

  function botReply() {
    if (isBotTyping) return;
    isBotTyping = true;
    var delay = 1000 + Math.random() * 1000;
    showTyping();
    setTimeout(function () {
      hideTyping();
      var reply = REPLIES[Math.floor(Math.random() * REPLIES.length)];
      addMessage(reply, 'agent');
      isBotTyping = false;
    }, delay);
  }

  function sendUserMessage() {
    var text = msgInput.value.trim();
    if (!text || isBotTyping) return;
    msgInput.value = '';
    addMessage(text, 'user');
    botReply();
  }

  function openPanel() {
    isOpen = true;
    panel.classList.add('chat-open');
    bubble.setAttribute('aria-expanded', 'true');
    // Hide badge
    if (badge) {
      badge.parentNode && badge.parentNode.removeChild(badge);
      badge = null;
    }
    if (currentStep === 'chat') msgInput && msgInput.focus();
  }

  function closePanel() {
    isOpen = false;
    panel.classList.remove('chat-open');
    bubble.setAttribute('aria-expanded', 'false');
  }

  function resetChat() {
    // Clear messages
    while (messages.firstChild) messages.removeChild(messages.firstChild);
    typingEl = null;
    isBotTyping = false;
    // Reset form
    inputName.value  = '';
    inputPhone.value = '';
    inputName.classList.remove('input-error');
    inputPhone.classList.remove('input-error');
    showStep('info');
  }

  function startChat() {
    var name  = inputName.value.trim();
    var phone = inputPhone.value.trim();
    var valid = true;

    if (!name) {
      inputName.classList.add('input-error');
      valid = false;
    } else {
      inputName.classList.remove('input-error');
    }
    if (!phone) {
      inputPhone.classList.add('input-error');
      valid = false;
    } else {
      inputPhone.classList.remove('input-error');
    }
    if (!valid) return;

    showStep('chat');
    // Greeting after 1.5s
    setTimeout(function () {
      addMessage('Xin chào ' + name + '! Tôi là Minh Anh. Tôi có thể giúp gì cho bạn hôm nay?', 'agent');
    }, 1500);
  }

  function endChat() {
    showStep('ended');
  }

  /* ─── Build DOM ──────────────────────────────────────────────────────── */
  function buildUI() {
    // Bubble
    bubble = document.createElement('button');
    bubble.id = 'furnora-chat-bubble';
    bubble.setAttribute('aria-label', 'Mở chat tư vấn');
    bubble.setAttribute('aria-expanded', 'false');
    bubble.innerHTML = '<i class="fa-solid fa-comments"></i>';

    // Panel
    panel = document.createElement('div');
    panel.id = 'furnora-chat-panel';
    panel.setAttribute('role', 'dialog');
    panel.setAttribute('aria-label', 'Tư vấn trực tuyến');
    panel.setAttribute('aria-modal', 'true');

    // Header
    var header = document.createElement('div');
    header.className = 'furnora-chat-header';
    var title = document.createElement('h2');
    title.textContent = 'Tư vấn trực tuyến';
    var closeBtn = document.createElement('button');
    closeBtn.className = 'furnora-chat-close';
    closeBtn.setAttribute('aria-label', 'Đóng chat');
    closeBtn.innerHTML = '<i class="fa-solid fa-xmark"></i>';
    header.appendChild(title);
    header.appendChild(closeBtn);

    // Steps container
    var stepsWrap = document.createElement('div');
    stepsWrap.className = 'furnora-steps';

    // ── Step 1: Info form
    stepInfo = document.createElement('div');
    stepInfo.id = 'furnora-step-info';
    stepInfo.style.display = 'flex';

    var infoP = document.createElement('p');
    infoP.textContent = 'Vui lòng nhập thông tin để bắt đầu chat';
    inputName = document.createElement('input');
    inputName.type = 'text';
    inputName.placeholder = 'Họ tên *';
    inputName.setAttribute('autocomplete', 'name');
    inputPhone = document.createElement('input');
    inputPhone.type = 'tel';
    inputPhone.placeholder = 'Số điện thoại *';
    inputPhone.setAttribute('autocomplete', 'tel');
    var startBtn = document.createElement('button');
    startBtn.className = 'furnora-btn-start';
    startBtn.textContent = 'Bắt đầu chat';

    stepInfo.appendChild(infoP);
    stepInfo.appendChild(inputName);
    stepInfo.appendChild(inputPhone);
    stepInfo.appendChild(startBtn);

    // ── Step 2: Chat
    stepChat = document.createElement('div');
    stepChat.id = 'furnora-step-chat';
    stepChat.style.display = 'none';

    var agentBar = document.createElement('div');
    agentBar.className = 'furnora-agent-bar';
    agentBar.innerHTML = 'Nhân viên: <strong>Minh Anh</strong> <span>đang phục vụ bạn</span>';

    messages = document.createElement('div');
    messages.className = 'furnora-messages';
    messages.setAttribute('aria-live', 'polite');
    messages.setAttribute('aria-label', 'Tin nhắn');

    var inputRow = document.createElement('div');
    inputRow.className = 'furnora-input-row';
    msgInput = document.createElement('input');
    msgInput.type = 'text';
    msgInput.placeholder = 'Nhập tin nhắn…';
    msgInput.setAttribute('aria-label', 'Nhập tin nhắn');
    var sendBtn = document.createElement('button');
    sendBtn.className = 'furnora-btn-send';
    sendBtn.setAttribute('aria-label', 'Gửi tin nhắn');
    sendBtn.innerHTML = '<i class="fa-solid fa-paper-plane"></i>';
    inputRow.appendChild(msgInput);
    inputRow.appendChild(sendBtn);

    var endBtn = document.createElement('button');
    endBtn.className = 'furnora-btn-end';
    endBtn.textContent = 'Kết thúc chat';

    stepChat.appendChild(agentBar);
    stepChat.appendChild(messages);
    stepChat.appendChild(inputRow);
    stepChat.appendChild(endBtn);

    // ── Step 3: Ended
    stepEnded = document.createElement('div');
    stepEnded.id = 'furnora-step-ended';
    stepEnded.style.display = 'none';

    var endedIcon = document.createElement('i');
    endedIcon.className = 'fa-regular fa-circle-check';
    var endedP = document.createElement('p');
    endedP.textContent = 'Phiên chat đã kết thúc. Cảm ơn bạn!';
    var restartBtn = document.createElement('button');
    restartBtn.className = 'furnora-btn-restart';
    restartBtn.textContent = 'Chat lại';

    stepEnded.appendChild(endedIcon);
    stepEnded.appendChild(endedP);
    stepEnded.appendChild(restartBtn);

    // Assemble
    stepsWrap.appendChild(stepInfo);
    stepsWrap.appendChild(stepChat);
    stepsWrap.appendChild(stepEnded);

    panel.appendChild(header);
    panel.appendChild(stepsWrap);

    document.body.appendChild(bubble);
    document.body.appendChild(panel);

    /* ── Event listeners ── */
    bubble.addEventListener('click', function () {
      isOpen ? closePanel() : openPanel();
    });
    closeBtn.addEventListener('click', closePanel);
    startBtn.addEventListener('click', startChat);

    inputPhone.addEventListener('keydown', function (e) {
      if (e.key === 'Enter') startChat();
    });

    sendBtn.addEventListener('click', sendUserMessage);
    msgInput.addEventListener('keydown', function (e) {
      if (e.key === 'Enter') sendUserMessage();
    });

    endBtn.addEventListener('click', endChat);
    restartBtn.addEventListener('click', function () {
      resetChat();
      openPanel();
    });
  }

  /* ─── Notification badge after 8 s ──────────────────────────────────── */
  function scheduleNotification() {
    setTimeout(function () {
      if (isOpen) return; // already open, skip
      badge = document.createElement('span');
      badge.id = 'furnora-chat-badge';
      badge.textContent = '1';
      badge.setAttribute('aria-label', '1 tin nhắn mới');
      bubble.style.position = 'relative'; // ensure positioning context
      bubble.appendChild(badge);
    }, 8000);
  }

  /* ─── Init ───────────────────────────────────────────────────────────── */
  function init() {
    injectStyle();
    buildUI();
    scheduleNotification();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
