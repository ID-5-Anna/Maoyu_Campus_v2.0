function escapeHtml(value) {
    return String(value ?? '').replace(/[&<>"']/g, char => ({'&':'&amp;', '<':'&lt;', '>':'&gt;', '"':'&quot;', "'":'&#39;'}[char]));
}

// ==================== 全局变量 ====================
let currentSection = 'home';

// ==================== 页面切换功能 ====================
function showSection(sectionId) {
    console.log('切换到页面:', sectionId);

    // 隐藏所有section
    document.querySelectorAll('.section').forEach(section => {
        section.classList.remove('active');
    });

    // 显示目标section
    const targetSection = document.getElementById(sectionId);
    if (targetSection) {
        targetSection.classList.add('active');
        currentSection = sectionId;
    }

    // 更新导航栏active状态
    document.querySelectorAll('.nav-link').forEach(link => {
        link.classList.remove('active');
    });

    // 添加active到当前导航
    const activeLink = document.querySelector(`a[href="#${sectionId}"]`);
    if (activeLink) {
        activeLink.classList.add('active');
    }

    // 根据页面加载对应数据
    if (sectionId === 'gallery') {
        loadGallery();
    } else if (sectionId === 'map') {
        initCampusMap();
    } else if (sectionId === 'cats') {
        loadCats();
    }

    // 滚动到顶部
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

// ==================== 数据库猫咪档案 ====================
let cats = [];
let catFilter = 'all';

async function catRequest(path = '', options = {}) {
    const response = await apiFetch(`/api/cats${path}`, options);
    if (!response.ok) {
        const errors = {400: '请检查名字、位置和图片地址（http、https 或本站路径）。', 409: '今天已经点过赞啦，明天再来吧。', 404: '猫咪不存在，请刷新重试。', 403: '没有修改权限，或登录已过期，请刷新后重试。'};
        throw new Error(errors[response.status] || `请求失败（${response.status}），请稍后重试。`);
    }
    return response.status === 204 ? null : response.json();
}

function catText(tag, text, className) {
    const node = document.createElement(tag);
    node.textContent = text;
    if (className) node.className = className;
    return node;
}

function catImage(cat) {
    const image = document.createElement('img');
    const url = cat.imageUrl || '';
    image.src = /^(https?:\/\/|\/(?!\/))/i.test(url) ? url : '/cat-placeholder.svg';
    image.alt = cat.name;
    image.onerror = () => { image.onerror = null; image.src = '/cat-placeholder.svg'; };
    return image;
}

function renderCats() {
    const grid = document.getElementById('catsGrid');
    grid.replaceChildren();
    const visible = cats.filter(cat => catFilter === 'all' ||
        catFilter === 'friendly' && cat.isFriendly || catFilter === 'shy' && !cat.isFriendly ||
        catFilter === 'orange' && (cat.color || '').includes('橘'));
    if (!visible.length) grid.append(catText('p', '暂无符合条件的猫咪，可以新增档案。'));
    visible.forEach(cat => {
        const card = catText('div', '', 'cat-card');
        const imageBox = catText('div', '', 'cat-card-image');
        imageBox.append(catImage(cat));
        const content = catText('div', '', 'cat-card-content');
        content.append(catText('h3', ` ${cat.name}`), catText('p', ` ${cat.locationName}`, 'cat-location'),
            catText('p', `${cat.color || '毛色未填写'} · ${cat.isFriendly ? '亲人' : '害羞'}`, 'cat-tags'),
            catText('p', cat.description || '暂无介绍', 'cat-intro'));
        const actions = catText('div', '', 'cat-actions');
        const like = catText('button', ` ${cat.popularity || 0}`, 'detail-btn');
        like.onclick = async () => {
            like.disabled = true;
            try {
                const updated = await catRequest(`/${cat.id}/like`, {method: 'POST'});
                cats = cats.map(item => item.id === updated.id ? updated : item);
                renderCats(); renderRecommendedCat();
            } catch (error) { document.getElementById('catStatus').textContent = error.message; }
            finally { like.disabled = false; }
        };
        const edit = catText('button', '编辑档案', 'detail-btn');
        edit.onclick = () => openCatForm(cat);
        actions.append(like);
        if (window.currentUser?.admin) {
            const remove = catText('button', '删除档案', 'detail-btn');
            remove.onclick = () => deleteCat(cat);
            actions.append(edit, remove);
        }
        content.append(actions); card.append(imageBox, content); grid.append(card);
    });
}

function renderRecommendedCat() {
    document.getElementById('catCount').textContent = `${cats.length}只`;
    const root = document.getElementById('dailyCat');
    root.replaceChildren();
    const cat = [...cats].sort((a, b) => (b.popularity || 0) - (a.popularity || 0))[0];
    if (!cat) { root.append(catText('p', '暂无档案，去档案馆添加第一只猫咪吧！')); return; }
    const image = catText('div', '', 'daily-cat-image'); image.append(catImage(cat));
    const info = catText('div', '', 'daily-cat-info');
    info.append(catText('h3', ` ${cat.name}`), catText('p', cat.description || '暂无介绍', 'cat-desc'),
        catText('p', ` ${cat.locationName}`), catText('p', ` ${cat.popularity || 0} 次点赞`));
    root.append(image, info);
}

async function loadCats() {
    const status = document.getElementById('catStatus');
    status.textContent = '正在读取档案...';
    try {
        cats = await catRequest(); renderCats(); renderRecommendedCat(); status.textContent = '';
    } catch (error) {
        status.textContent = `读取失败：${error.message}`;
        document.getElementById('catCount').textContent = '数量暂不可用';
        document.getElementById('dailyCat').replaceChildren(catText('p', '档案加载失败，请重新进入档案馆重试。'));
    }
}

function filterCats(type, button) {
    catFilter = type;
    document.querySelectorAll('.filter-btn').forEach(item => item.classList.toggle('active', item === button));
    renderCats();
}

function closeCatForm() {
    const dialog = document.getElementById('catDialog');
    if (dialog.open) dialog.close();
    dialog.removeAttribute('open');
}

async function deleteCat(cat) {
    if (!window.currentUser?.admin || !confirm(`确定删除“${cat.name}”的档案吗？删除后数量将同步更新。`)) return;
    try { await catRequest(`/${cat.id}`, {method: 'DELETE'}); await loadCats(); }
    catch (error) { document.getElementById('catStatus').textContent = error.message; }
}

function openCatForm(cat = null) {
    if (!window.currentUser?.admin) return;
    document.getElementById('catForm').reset();
    document.getElementById('catFormTitle').textContent = cat ? '编辑猫咪档案' : '新增猫咪档案';
    document.getElementById('catId').value = cat?.id || '';
    document.getElementById('catName').value = cat?.name || '';
    document.getElementById('catLocation').value = cat?.locationName || '';
    document.getElementById('catDescription').value = cat?.description || '';
    document.getElementById('catImage').value = cat?.imageUrl || '';
    document.getElementById('catColor').value = cat?.color || '';
    document.getElementById('catFriendly').checked = cat?.isFriendly ?? true;
    document.getElementById('catFormStatus').textContent = '';
    document.getElementById('catDialog').showModal();
}

async function saveCat(event) {
    event.preventDefault();
    if (!window.currentUser?.admin) return;
    const button = document.getElementById('catSave'); button.disabled = true;
    const id = document.getElementById('catId').value;
    const body = {
        name: document.getElementById('catName').value.trim(),
        locationName: document.getElementById('catLocation').value.trim(),
        description: document.getElementById('catDescription').value.trim(),
        imageUrl: document.getElementById('catImage').value.trim(),
        color: document.getElementById('catColor').value.trim(),
        isFriendly: document.getElementById('catFriendly').checked
    };
    try {
        await catRequest(id ? `/${id}` : '', {method: id ? 'PUT' : 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify(body)});
        closeCatForm(); await loadCats(); showSuccessMessage('猫咪档案已保存');
    } catch (error) { document.getElementById('catFormStatus').textContent = error.message; }
    finally { button.disabled = false; }
}

// ==================== 地图功能 ====================
function showMapPopup(catName, location) {
    alert(` ${catName}\n 位置：${location}\n\n点击可查看详细信息`);
}

// ==================== AI聊天功能 ====================

function isSafeMarkdownUrl(url) {
    return /^(https?:\/\/|mailto:|\/(?!\/))/i.test(String(url || '').trim());
}

function formatMarkdownEmphasis(text) {
    return text
        .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
        .replace(/__([^_]+)__/g, '<strong>$1</strong>')
        .replace(/~~([^~]+)~~/g, '<del>$1</del>')
        .replace(/\*([^*\n]+)\*/g, '<em>$1</em>')
        .replace(/(^|[^\w])_([^_\n]+)_(?=$|[^\w])/g, '$1<em>$2</em>');
}

function renderMarkdownInline(raw) {
    const stashes = [];
    const stash = html => {
        const token = `\u0000${stashes.length}\u0000`;
        stashes.push(html);
        return token;
    };
    let text = String(raw ?? '');
    text = text.replace(/`([^`\n]+)`/g, (_, code) => stash(`<code>${escapeHtml(code)}</code>`));
    text = text.replace(/!\[([^\]]*)\]\(([^)\s]+)(?:\s+"[^"]*")?\)/g, (match, alt, url) => {
        if (!isSafeMarkdownUrl(url)) return match;
        return stash(`<img src="${escapeHtml(url.trim())}" alt="${escapeHtml(alt)}" loading="lazy">`);
    });
    text = text.replace(/\[([^\]]+)\]\(([^)\s]+)(?:\s+"[^"]*")?\)/g, (match, label, url) => {
        if (!isSafeMarkdownUrl(url)) return match;
        const labelHtml = formatMarkdownEmphasis(escapeHtml(label));
        return stash(`<a href="${escapeHtml(url.trim())}" target="_blank" rel="noopener noreferrer">${labelHtml}</a>`);
    });
    text = formatMarkdownEmphasis(escapeHtml(text));
    return text.replace(/\u0000(\d+)\u0000/g, (_, index) => stashes[Number(index)]);
}

function isMarkdownTableSeparator(line) {
    return /^\s*\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)+\|?\s*$/.test(line);
}

function splitMarkdownTableRow(line) {
    let row = line.trim();
    if (row.startsWith('|')) row = row.slice(1);
    if (row.endsWith('|')) row = row.slice(0, -1);
    return row.split('|').map(cell => cell.trim());
}

function renderMarkdown(markdown) {
    const lines = String(markdown ?? '').replace(/\r\n?/g, '\n').split('\n');
    const html = [];
    let index = 0;

    const unordered = line => /^\s*[-*+]\s+(.+)$/.exec(line);
    const ordered = line => /^\s*\d+[.)]\s+(.+)$/.exec(line);
    const blockStart = line =>
        /^\s{0,3}(#{1,6})\s+/.test(line) ||
        /^\s*```/.test(line) ||
        /^\s*>\s?/.test(line) ||
        /^\s*[-*+]\s+/.test(line) ||
        /^\s*\d+[.)]\s+/.test(line) ||
        /^\s{0,3}([-*_])(\s*\1){2,}\s*$/.test(line);
    const tableStart = (line, next) => line.includes('|') && next !== undefined && isMarkdownTableSeparator(next);

    while (index < lines.length) {
        const line = lines[index];
        if (!line.trim()) {
            index++;
            continue;
        }

        const fence = /^\s*```([\w-]*)\s*$/.exec(line);
        if (fence) {
            const language = fence[1].replace(/[^\w-]/g, '');
            index++;
            const codeLines = [];
            while (index < lines.length && !/^\s*```\s*$/.test(lines[index])) {
                codeLines.push(lines[index]);
                index++;
            }
            if (index < lines.length) index++;
            html.push(`<pre><code${language ? ` class="language-${language}"` : ''}>${escapeHtml(codeLines.join('\n'))}</code></pre>`);
            continue;
        }

        const heading = /^\s{0,3}(#{1,6})\s+(.*)$/.exec(line);
        if (heading) {
            const level = heading[1].length;
            const content = heading[2].replace(/\s+#+\s*$/, '');
            html.push(`<h${level}>${renderMarkdownInline(content)}</h${level}>`);
            index++;
            continue;
        }

        if (/^\s{0,3}([-*_])(\s*\1){2,}\s*$/.test(line)) {
            html.push('<hr>');
            index++;
            continue;
        }

        if (tableStart(line, lines[index + 1])) {
            const headers = splitMarkdownTableRow(line);
            index += 2;
            const rows = [];
            while (index < lines.length && lines[index].trim() && lines[index].includes('|')) {
                rows.push(splitMarkdownTableRow(lines[index]));
                index++;
            }
            const head = headers.map(cell => `<th>${renderMarkdownInline(cell)}</th>`).join('');
            const body = rows.map(row => `<tr>${row.map(cell => `<td>${renderMarkdownInline(cell)}</td>`).join('')}</tr>`).join('');
            html.push(`<div class="md-table-wrap"><table><thead><tr>${head}</tr></thead><tbody>${body}</tbody></table></div>`);
            continue;
        }

        if (/^\s*>\s?/.test(line)) {
            const quoteLines = [];
            while (index < lines.length && /^\s*>\s?/.test(lines[index])) {
                quoteLines.push(lines[index].replace(/^\s*>\s?/, ''));
                index++;
            }
            html.push(`<blockquote>${renderMarkdown(quoteLines.join('\n'))}</blockquote>`);
            continue;
        }

        if (unordered(line)) {
            const items = [];
            while (index < lines.length) {
                const match = unordered(lines[index]);
                if (!match) break;
                items.push(`<li>${renderMarkdownInline(match[1])}</li>`);
                index++;
            }
            html.push(`<ul>${items.join('')}</ul>`);
            continue;
        }

        if (ordered(line)) {
            const items = [];
            while (index < lines.length) {
                const match = ordered(lines[index]);
                if (!match) break;
                items.push(`<li>${renderMarkdownInline(match[1])}</li>`);
                index++;
            }
            html.push(`<ol>${items.join('')}</ol>`);
            continue;
        }

        const paragraphLines = [];
        while (index < lines.length && lines[index].trim() &&
               !blockStart(lines[index]) && !tableStart(lines[index], lines[index + 1])) {
            paragraphLines.push(lines[index]);
            index++;
        }
        if (paragraphLines.length) {
            html.push(`<p>${renderMarkdownInline(paragraphLines.join('\n')).replace(/\n/g, '<br>')}</p>`);
        } else {
            html.push(`<p>${renderMarkdownInline(line)}</p>`);
            index++;
        }
    }

    return html.join('');
}

function applyUserAvatar(avatarElement, user) {
    if (!avatarElement) return;
    const url = user?.avatarUrl;
    avatarElement.classList.toggle('has-user-avatar', !!url);
    avatarElement.style.backgroundImage = url ? `url("${String(url).replace(/"/g, '\\"')}")` : '';
}

function refreshChatUserAvatars() {
    document.querySelectorAll('#chatMessages .user-message .message-avatar')
        .forEach(avatar => applyUserAvatar(avatar, window.currentUser));
}

// 发送消息
async function sendMessage() {
    const input = document.getElementById('chatInput');
    const message = input.value.trim();

    if (message === '') return;

    // 添加用户消息
    addMessage(message, 'user');

    // 清空输入框
    input.value = '';

    // 显示加载动画
    addLoadingMessage();

    try {
        // 调用后端AI接口
        const response = await apiFetch('/api/ai/chat', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({
                message: message
            })
        });

        if (!response.ok) {
            throw new Error('网络请求失败');
        }

        const data = await response.json();

        // 移除加载动画
        removeLoadingMessage();

        // 添加AI回复
        addMessage(data.reply, 'bot');

    } catch (error) {
        console.error('AI请求失败:', error);
        removeLoadingMessage();
        addMessage('抱歉，艾维（Avi）暂时无法回复，请稍后再试 ', 'bot');
    }
}

// 添加消息到聊天框
function addMessage(text, type) {
    const messagesContainer = document.getElementById('chatMessages');
    const messageDiv = document.createElement('div');
    messageDiv.className = `message ${type}-message`;

    const avatar = document.createElement('div');
    avatar.className = 'message-avatar';
    if (type === 'user') applyUserAvatar(avatar, window.currentUser);

    const content = document.createElement('div');
    content.className = 'message-content';
    if (type === 'bot') {
        content.innerHTML = renderMarkdown(text);
    } else {
        const paragraph = document.createElement('p');
        paragraph.textContent = text;
        content.append(paragraph);
    }

    messageDiv.appendChild(avatar);
    messageDiv.appendChild(content);
    messagesContainer.appendChild(messageDiv);

    // 滚动到底部
    messagesContainer.scrollTop = messagesContainer.scrollHeight;
}

// 添加加载动画
function addLoadingMessage() {
    const messagesContainer = document.getElementById('chatMessages');
    const loadingDiv = document.createElement('div');
    loadingDiv.className = 'message bot-message loading-message';
    loadingDiv.id = 'loadingMessage';

    const avatar = document.createElement('div');
    avatar.className = 'message-avatar';
    avatar.textContent = '';

    const content = document.createElement('div');
    content.className = 'message-content';
    content.innerHTML = '<p>正在思考中<span class="loading-dots">...</span></p>';

    loadingDiv.appendChild(avatar);
    loadingDiv.appendChild(content);
    messagesContainer.appendChild(loadingDiv);

    // 滚动到底部
    messagesContainer.scrollTop = messagesContainer.scrollHeight;
}

// 移除加载动画
function removeLoadingMessage() {
    const loadingMsg = document.getElementById('loadingMessage');
    if (loadingMsg) {
        loadingMsg.remove();
    }
}

// 快捷问题
function askQuestion(question) {
    document.getElementById('chatInput').value = question;
    sendMessage();
}

// 回车发送消息
function handleEnter(event) {
    if (event.key === 'Enter') {
        sendMessage();
    }
}

// ==================== Avi 界面精灵 ====================
const AVI_ART = {
    sit: 'art/avi/sit.webp',
    look: 'art/avi/look.webp',
    chat: 'art/avi/chat.webp',
    sleep: 'art/avi/sleep.webp'
};
let aviIdleTimer = null;

function aviPanelIsOpen() {
    const panel = document.getElementById('aviChatPanel');
    return !!(panel && !panel.hidden);
}

function setAviSprite(art) {
    const image = document.getElementById('aviSpriteImage');
    if (image && image.getAttribute('src') !== art) image.src = art;
}

function stopAviIdleTimer() {
    if (aviIdleTimer) {
        clearTimeout(aviIdleTimer);
        aviIdleTimer = null;
    }
}

function scheduleAviSleep() {
    stopAviIdleTimer();
    if (aviPanelIsOpen()) return;
    aviIdleTimer = setTimeout(() => {
        if (aviPanelIsOpen()) return;
        setAviSprite(AVI_ART.sleep);
        document.getElementById('aviSprite')?.classList.add('is-sleeping');
    }, 45000);
}

function wakeAviSprite() {
    stopAviIdleTimer();
    document.getElementById('aviSprite')?.classList.remove('is-sleeping');
    if (!aviPanelIsOpen()) setAviSprite(AVI_ART.look);
}

function openAviChat() {
    const panel = document.getElementById('aviChatPanel');
    const sprite = document.getElementById('aviSprite');
    if (!panel) return;
    stopAviIdleTimer();
    panel.hidden = false;
    ensureAviPanelPosition();
    sprite?.setAttribute('aria-expanded', 'true');
    sprite?.classList.remove('is-sleeping');
    document.getElementById('aviDock')?.classList.add('is-open');
    setAviSprite(AVI_ART.chat);
    setTimeout(() => document.getElementById('chatInput')?.focus({ preventScroll: true }), 80);
}

function closeAviChat(returnFocus = false) {
    const panel = document.getElementById('aviChatPanel');
    const sprite = document.getElementById('aviSprite');
    if (!panel) return;
    panel.hidden = true;
    sprite?.setAttribute('aria-expanded', 'false');
    document.getElementById('aviDock')?.classList.remove('is-open');
    if (returnFocus) sprite?.focus({ preventScroll: true });
    setAviSprite(AVI_ART.sit);
    scheduleAviSleep();
}

function toggleAviChat() {
    if (aviPanelIsOpen()) closeAviChat();
    else openAviChat();
}

// ==================== Avi 拖动与位置记忆 ====================
const AVI_POSITION_KEYS = {
    sprite: 'maoyu.aviSpritePosition',
    panel: 'maoyu.aviPanelPosition'
};

function readAviPosition(key) {
    try {
        const value = JSON.parse(localStorage.getItem(key) || 'null');
        return value && Number.isFinite(value.left) && Number.isFinite(value.top) ? value : null;
    } catch (error) {
        return null;
    }
}

function saveAviPosition(key, element) {
    const left = parseFloat(element.style.left);
    const top = parseFloat(element.style.top);
    if (!Number.isFinite(left) || !Number.isFinite(top)) return;
    try {
        localStorage.setItem(key, JSON.stringify({left: Math.round(left), top: Math.round(top)}));
    } catch (error) {
        // Local storage can be unavailable in private mode; dragging still works without persistence.
    }
}

function getTransformTranslation(element) {
    const transform = getComputedStyle(element).transform;
    if (!transform || transform === 'none') return {x: 0, y: 0};
    const match = transform.match(/^matrix\(([^)]+)\)$/);
    if (!match) return {x: 0, y: 0};
    const values = match[1].split(',').map(Number);
    return {x: values[4] || 0, y: values[5] || 0};
}

function clampAviPosition(element) {
    if (!element || element.hidden) return;
    const width = element.offsetWidth;
    const height = element.offsetHeight;
    if (!width || !height) return;
    let left = parseFloat(element.style.left);
    let top = parseFloat(element.style.top);
    if (!Number.isFinite(left) || !Number.isFinite(top)) {
        const rect = element.getBoundingClientRect();
        left = rect.left;
        top = rect.top;
    }
    const maxLeft = Math.max(8, window.innerWidth - width - 8);
    const maxTop = Math.max(8, window.innerHeight - height - 8);
    element.style.left = `${Math.min(Math.max(8, left), maxLeft)}px`;
    element.style.top = `${Math.min(Math.max(8, top), maxTop)}px`;
    element.style.right = 'auto';
    element.style.bottom = 'auto';
}

function setAviPosition(element, left, top) {
    if (!element) return;
    element.style.left = `${left}px`;
    element.style.top = `${top}px`;
    element.style.right = 'auto';
    element.style.bottom = 'auto';
    clampAviPosition(element);
}

function ensureAviPanelPosition() {
    const panel = document.getElementById('aviChatPanel');
    if (!panel || panel.hidden) return;
    const stored = readAviPosition(AVI_POSITION_KEYS.panel);
    if (stored) {
        panel.dataset.aviPositioned = '1';
        setAviPosition(panel, stored.left, stored.top);
        return;
    }
    if (panel.dataset.aviPositioned === '1') {
        clampAviPosition(panel);
        return;
    }
    const sprite = document.getElementById('aviSprite');
    if (!sprite) return;
    const spriteRect = sprite.getBoundingClientRect();
    const panelWidth = panel.offsetWidth;
    const panelHeight = panel.offsetHeight;
    if (!panelWidth || !panelHeight) return;
    let left = spriteRect.right - panelWidth;
    let top = spriteRect.top - panelHeight - 10;
    if (top < 8) {
        top = Math.max(8, Math.min(spriteRect.top, window.innerHeight - panelHeight - 8));
        left = spriteRect.left - panelWidth - 10;
        if (left < 8) {
            left = Math.max(8, window.innerWidth - panelWidth - 8);
            top = Math.max(8, window.innerHeight - panelHeight - 8);
        }
    }
    panel.dataset.aviPositioned = '1';
    setAviPosition(panel, left, top);
}

function makeAviDraggable(element, handle, options = {}) {
    if (!element || !handle) return;
    let pointerId = null;
    let startX = 0;
    let startY = 0;
    let startLeft = 0;
    let startTop = 0;
    let moved = false;

    handle.addEventListener('dragstart', event => event.preventDefault());
    handle.addEventListener('pointerdown', event => {
        moved = false;
        if (event.pointerType === 'mouse' && event.button !== 0) return;
        if (options.ignoreSelector && event.target.closest && event.target.closest(options.ignoreSelector)) return;
        const rect = element.getBoundingClientRect();
        const translation = getTransformTranslation(element);
        const storedLeft = parseFloat(element.style.left);
        const storedTop = parseFloat(element.style.top);
        pointerId = event.pointerId;
        startX = event.clientX;
        startY = event.clientY;
        startLeft = Number.isFinite(storedLeft) ? storedLeft : rect.left - translation.x;
        startTop = Number.isFinite(storedTop) ? storedTop : rect.top - translation.y;
        try { handle.setPointerCapture(pointerId); } catch (error) { /* pointer capture is optional */ }
        element.classList.add('is-dragging');
    });

    handle.addEventListener('pointermove', event => {
        if (event.pointerId !== pointerId) return;
        const dx = event.clientX - startX;
        const dy = event.clientY - startY;
        if (!moved && Math.hypot(dx, dy) < 5) return;
        moved = true;
        event.preventDefault();
        const width = element.offsetWidth;
        const height = element.offsetHeight;
        const maxLeft = Math.max(8, window.innerWidth - width - 8);
        const maxTop = Math.max(8, window.innerHeight - height - 8);
        element.style.left = `${Math.min(Math.max(8, startLeft + dx), maxLeft)}px`;
        element.style.top = `${Math.min(Math.max(8, startTop + dy), maxTop)}px`;
        element.style.right = 'auto';
        element.style.bottom = 'auto';
    });

    const finish = event => {
        if (event.pointerId !== pointerId) return;
        if (handle.hasPointerCapture(pointerId)) {
            try { handle.releasePointerCapture(pointerId); } catch (error) { /* ignore */ }
        }
        element.classList.remove('is-dragging');
        if (moved && options.onEnd) options.onEnd(element);
        const dragged = moved;
        moved = false;
        pointerId = null;
        if (dragged) {
            element.dataset.suppressClick = '1';
            setTimeout(() => { delete element.dataset.suppressClick; }, 100);
        }
    };
    handle.addEventListener('pointerup', finish);
    handle.addEventListener('pointercancel', finish);

    element.addEventListener('click', event => {
        if (element.dataset.suppressClick === '1') {
            delete element.dataset.suppressClick;
            event.preventDefault();
            event.stopImmediatePropagation();
        }
    }, true);
}

function initializeAviDragging() {
    const sprite = document.getElementById('aviSprite');
    const panel = document.getElementById('aviChatPanel');
    if (!sprite || !panel) return;
    const storedSprite = readAviPosition(AVI_POSITION_KEYS.sprite);
    if (storedSprite) setAviPosition(sprite, storedSprite.left, storedSprite.top);
    makeAviDraggable(sprite, sprite, {
        onEnd: element => saveAviPosition(AVI_POSITION_KEYS.sprite, element)
    });
    makeAviDraggable(panel, panel.querySelector('.chat-header'), {
        ignoreSelector: 'button, a, input, textarea, select',
        onEnd: element => saveAviPosition(AVI_POSITION_KEYS.panel, element)
    });
    window.addEventListener('resize', () => {
        if (sprite.style.left) clampAviPosition(sprite);
        if (!panel.hidden && panel.style.left) clampAviPosition(panel);
    });
}

// ==================== 个人资料 ====================
let profileAvatarPreviewUrl = null;

function profileInitial(username) {
    const text = String(username || '').trim();
    return text ? text.charAt(0).toUpperCase() : '?';
}

function setProfileAvatar(image, fallback, avatarUrl, username) {
    if (avatarUrl) {
        image.src = avatarUrl;
        image.hidden = false;
        fallback.hidden = true;
        fallback.textContent = '';
    } else {
        image.hidden = true;
        image.removeAttribute('src');
        fallback.hidden = false;
        fallback.textContent = profileInitial(username);
    }
}

function updateAccountChip(user) {
    if (!user) return;
    document.getElementById('accountName').textContent = `${user.username} · ${user.admin ? '管理员' : '校园用户'}`;
    setProfileAvatar(document.getElementById('accountAvatar'), document.getElementById('accountAvatarFallback'), user.avatarUrl, user.username);
    refreshChatUserAvatars();
}

function setProfilePreview(avatarUrl, username) {
    setProfileAvatar(document.getElementById('profileAvatarImage'), document.getElementById('profileAvatarFallback'), avatarUrl, username);
}

function releaseProfilePreview() {
    if (profileAvatarPreviewUrl) {
        URL.revokeObjectURL(profileAvatarPreviewUrl);
        profileAvatarPreviewUrl = null;
    }
}

function populateProfileSummary(user) {
    document.getElementById('profileUsername').textContent = user.username;
    document.getElementById('profileRole').textContent = user.admin ? '管理员' : '校园用户';
    document.getElementById('profileLoginDays').textContent = user.loginDays ?? 0;
    document.getElementById('profileJoinedDays').textContent = user.joinedDays ?? 0;
}

function openProfileDialog() {
    const user = window.currentUser;
    const dialog = document.getElementById('profileDialog');
    if (!user || !dialog || dialog.open) return;
    releaseProfilePreview();
    document.getElementById('profileForm').reset();
    const status = document.getElementById('profileStatus');
    status.textContent = '';
    status.classList.remove('success');
    const now = new Date();
    const birthdayInput = document.getElementById('profileBirthday');
    birthdayInput.max = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
    birthdayInput.value = user.birthday || '';
    document.getElementById('profileBio').value = user.bio || '';
    populateProfileSummary(user);
    setProfilePreview(user.avatarUrl, user.username);
    dialog.showModal();
}

function closeProfileDialog() {
    const dialog = document.getElementById('profileDialog');
    if (dialog?.open) dialog.close();
    releaseProfilePreview();
}

function previewProfileAvatar(event) {
    const user = window.currentUser;
    const input = event.target;
    const file = input.files && input.files[0];
    const status = document.getElementById('profileStatus');
    if (!file) {
        releaseProfilePreview();
        setProfilePreview(user?.avatarUrl, user?.username);
        return;
    }
    const allowedTypes = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];
    if (!allowedTypes.includes(file.type)) {
        status.textContent = '头像仅支持 JPG、PNG、WebP 或 GIF 图片';
        input.value = '';
        return;
    }
    if (file.size > 5 * 1024 * 1024) {
        status.textContent = '头像文件不能超过 5MB';
        input.value = '';
        return;
    }
    status.textContent = '';
    releaseProfilePreview();
    profileAvatarPreviewUrl = URL.createObjectURL(file);
    setProfilePreview(profileAvatarPreviewUrl, user?.username);
}

async function saveProfile(event) {
    event.preventDefault();
    const user = window.currentUser;
    const status = document.getElementById('profileStatus');
    if (!user) return;
    const fileInput = document.getElementById('profileAvatarInput');
    const file = fileInput.files && fileInput.files[0];
    const bio = document.getElementById('profileBio').value.trim();

    if (bio.length > 200) {
        status.textContent = '个性签名最多 200 个字符';
        status.classList.remove('success');
        return;
    }

    const formData = new FormData();
    formData.append('birthday', document.getElementById('profileBirthday').value);
    formData.append('bio', bio);
    if (file) formData.append('avatar', file);

    const button = document.getElementById('profileSave');
    button.disabled = true;
    button.textContent = '保存中...';
    status.textContent = '';
    status.classList.remove('success');

    try {
        const response = await apiFetch('/api/auth/profile', {method: 'POST', body: formData});
        if (!response.ok) {
            const message = response.status === 413 ? '头像文件过大，请选择 5MB 以内的图片。'
                : response.status === 400 ? '请检查头像、生日或个性签名后重试。'
                : '保存失败，请稍后重试。';
            throw new Error(message);
        }
        const updated = await response.json();
        window.currentUser = updated;
        updateAccountChip(updated);
        populateProfileSummary(updated);
        fileInput.value = '';
        releaseProfilePreview();
        setProfilePreview(updated.avatarUrl, updated.username);
        document.getElementById('profileBirthday').value = updated.birthday || '';
        document.getElementById('profileBio').value = updated.bio || '';
        status.textContent = '资料已保存';
        status.classList.add('success');
    } catch (error) {
        status.textContent = error.message || '保存失败，请稍后重试。';
    } finally {
        button.disabled = false;
        button.textContent = '保存资料';
    }
}

// ==================== 登录欢迎卡片 ====================
function closeWelcomeDialog() {
    const dialog = document.getElementById('welcomeDialog');
    if (dialog?.open) dialog.close();
}

async function showWelcomeIfNeeded() {
    if (!window.currentUser) return;
    // The login success handler marks the session, so this works even if the login page JS was cached.
    let pending = window.currentUser.welcomePending === true;
    try {
        if (sessionStorage.getItem('maoyuWelcomePending') === '1') {
            pending = true;
            sessionStorage.removeItem('maoyuWelcomePending');
        }
    } catch (error) {
        // sessionStorage may be unavailable; the server-side session flag above still works.
    }
    if (!pending) return;
    const dialog = document.getElementById('welcomeDialog');
    if (!dialog) return;
    const dayElement = document.getElementById('welcomeDay');
    const greetingElement = document.getElementById('welcomeGreeting');
    dayElement.textContent = window.currentUser.joinedDays ?? 1;
    greetingElement.textContent = '艾维正在想一句新的问候…';
    greetingElement.classList.add('is-loading');
    dialog.showModal();
    try {
        const response = await apiFetch('/api/ai/welcome', {method: 'POST'});
        if (!response.ok) throw new Error('welcome request failed');
        const data = await response.json();
        if (data.dayNumber) dayElement.textContent = data.dayNumber;
        if (data.greeting) greetingElement.textContent = data.greeting;
    } catch (error) {
        greetingElement.textContent = '今天也要和校园里的毛茸茸邻居好好打招呼呀～';
    } finally {
        greetingElement.classList.remove('is-loading');
    }
}

// ==================== 照片墙功能 ====================

// 加载照片墙
async function loadGallery() {
    try {
        console.log(' 开始加载照片墙...');

        const gallery = document.getElementById('photoGallery');

        if (!gallery) {
            console.error(' 找不到 photoGallery 元素');
            return;
        }

        // 显示加载中
        gallery.innerHTML = '<p class="no-data">加载中...</p>';

        const response = await apiFetch('/api/photos');

        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }

        const photos = await response.json();
        console.log(' 成功加载照片:', photos.length, '张');
        console.log('照片数据:', photos);

        gallery.innerHTML = '';

        if (photos.length === 0) {
            gallery.innerHTML = '<p class="no-data">还没有照片，快来上传第一张吧！</p>';
            return;
        }

        photos.forEach((photo, index) => {
            console.log(`照片 ${index + 1}:`, {
                id: photo.id,
                photoUrl: photo.photoUrl,
                description: photo.description
            });

            const photoCard = document.createElement('div');
            photoCard.className = 'photo-card';

            // 构建完整的图片URL
            const imageUrl = photo.photoUrl.startsWith('http')
                ? photo.photoUrl
                : photo.photoUrl;

            console.log('完整图片URL:', imageUrl);

            photoCard.innerHTML = `
                <div class="photo-image">
                    <img src="${escapeHtml(imageUrl)}"
                         alt="${escapeHtml(photo.description || '猫咪照片')}"
                         onload="console.log(' 图片加载成功')"
                         onerror="console.error(' 图片加载失败'); this.src='data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22300%22 height=%22300%22%3E%3Crect fill=%22%23ddd%22 width=%22300%22 height=%22300%22/%3E%3Ctext fill=%22%23999%22 x=%2250%25%22 y=%2250%25%22 text-anchor=%22middle%22 dy=%22.3em%22%3E图片加载失败%3C/text%3E%3C/svg%3E';">
                </div>
                <div class="photo-info">
                    <p class="photo-desc">${escapeHtml(photo.description || '无描述')}</p>
                    <div class="photo-meta">
                        <span class="photo-uploader"> ${escapeHtml(photo.uploaderName || '匿名')}</span>
                        <button type="button" class="like-btn photo-heart" onclick="likePhoto(${photo.id}, event)" aria-label="点赞">♡
                             <span class="like-count">${photo.likes || 0}</span></button>
                    </div>
                    ${photo.createdAt ? `<small class="photo-time">${formatDate(photo.createdAt)}</small>` : ''}
                </div>
            `;
            if (window.currentUser?.admin) {
                const remove = document.createElement('button');
                remove.type = 'button';
                remove.className = 'photo-delete-btn';
                remove.textContent = '删除照片';
                remove.addEventListener('click', () => deleteGalleryPhoto(photo.id, remove));
                photoCard.querySelector('.photo-info').append(remove);
            }
            gallery.appendChild(photoCard);
        });

        console.log(' 照片墙渲染完成');

    } catch (error) {
        console.error(' 加载照片失败:', error);
        const gallery = document.getElementById('photoGallery');
        if (gallery) {
            gallery.innerHTML = `
                <div class="error-message">
                    <p> 加载照片失败</p>
                    <p>${error.message}</p>
                    <button onclick="loadGallery()" class="retry-btn">重试</button>
                </div>
            `;
        }
    }
}

async function deleteGalleryPhoto(photoId, button) {
    if (!window.currentUser?.admin) return;
    if (!confirm('确定删除这张照片吗？照片墙记录和本地上传文件将被移除。')) return;
    button.disabled = true;
    try {
        const response = await apiFetch(`/api/photos/${photoId}`, {method: 'DELETE'});
        if (response.status === 403) throw new Error('没有删除权限，或登录已过期，请刷新重试。');
        if (response.status === 404) { await loadGallery(); throw new Error('这张照片已被删除。'); }
        if (!response.ok) throw new Error('删除失败，请稍后重试。');
        await loadGallery();
        showSuccessMessage('照片已删除');
    } catch (error) { alert(error.message); }
    finally { button.disabled = false; }
}

// 格式化日期
function formatDate(dateString) {
    if (!dateString) return '';
    try {
        const date = new Date(dateString);
        return date.toLocaleString('zh-CN', {
            year: 'numeric',
            month: '2-digit',
            day: '2-digit',
            hour: '2-digit',
            minute: '2-digit'
        });
    } catch (e) {
        return '';
    }
}

// ==================== 照片上传功能 ====================

// 显示上传模态框
function showUploadModal() {
    const modal = document.getElementById('uploadModal');
    if (modal) {
        modal.style.display = 'block';
        // 防止背景滚动
        document.body.style.overflow = 'hidden';
    } else {
        console.error(' 找不到 uploadModal 元素');
    }
}

// 关闭上传模态框
function closeUploadModal() {
    const modal = document.getElementById('uploadModal');
    if (modal) {
        modal.style.display = 'none';
        // 恢复背景滚动
        document.body.style.overflow = 'auto';
    }

    const form = document.getElementById('uploadForm');
    if (form) {
        form.reset();
    }

    const preview = document.getElementById('imagePreview');
    if (preview) {
        preview.innerHTML = '';
    }

    // 恢复按钮状态
    const submitBtn = document.getElementById('submitBtn');
    if (submitBtn) {
        submitBtn.textContent = '上传照片';
        submitBtn.disabled = false;
        submitBtn.classList.remove('uploading');
    }
}

// 点赞照片
async function likePhoto(photoId, event) {
 event.stopPropagation(); const button=event.currentTarget;
 if(button.disabled)return; button.disabled=true;
 try {
  const response=await apiFetch(`/api/photos/${photoId}/like`,{method:'POST'});
  if(response.status===409){alert('今天已经点过赞啦，明天再来吧。');return;}
  const result=await response.json(); if(!response.ok || !result.success)throw new Error('点赞失败');
  const count=button.querySelector('.like-count');
  // Older running servers may return success without a likes field.
  // Never replace the visible count with an absent value.
  if (Number.isInteger(result.likes) && result.likes >= 0) count.textContent=String(result.likes);
  else {
   const previous=Number.parseInt(count.textContent,10);
   if(Number.isFinite(previous)) count.textContent=String(previous+1);
  }
  button.classList.add('is-liked');
  if(!matchMedia('(prefers-reduced-motion: reduce)').matches)for(let i=0;i<8;i++){
   const p=document.createElement('i');p.className='heart-particle';
   p.style.setProperty('--dx',`${Math.cos(i*Math.PI/4)*35}px`);p.style.setProperty('--dy',`${Math.sin(i*Math.PI/4)*35-15}px`);
   button.append(p);setTimeout(()=>p.remove(),700);
  }
 }catch(error){alert('点赞失败，请稍后重试。');}finally{button.disabled=false;}
}

// 成功提示
function showSuccessMessage(message) {
    const toast = document.createElement('div');
    toast.style.cssText = `
        position: fixed;
        top: 20px;
        right: 20px;
        background: #4CAF50;
        color: white;
        padding: 15px 25px;
        border-radius: 10px;
        box-shadow: 0 4px 15px rgba(0,0,0,0.2);
        z-index: 9999;
        animation: slideInRight 0.3s;
        font-size: 16px;
    `;
    toast.textContent = message;
    document.body.appendChild(toast);

    setTimeout(() => {
        toast.style.animation = 'slideOutRight 0.3s';
        setTimeout(() => {
            if (document.body.contains(toast)) {
                document.body.removeChild(toast);
            }
        }, 300);
    }, 3000);
}

// ==================== 页面初始化 ====================

document.addEventListener('DOMContentLoaded', async function() {
    const user = await authReady;
    if (!user) return;
    updateAccountChip(user);
    document.getElementById('addCatButton').hidden = !user.admin;
    const dialog = document.getElementById('catDialog');
    dialog.addEventListener('cancel', event => { event.preventDefault(); closeCatForm(); });
    dialog.addEventListener('click', event => {
        const rect = dialog.getBoundingClientRect();
        if (event.target === dialog && (event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom)) closeCatForm();
    });

    // 个人资料弹窗
    document.getElementById('accountProfileButton')?.addEventListener('click', openProfileDialog);
    const profileDialog = document.getElementById('profileDialog');
    if (profileDialog) {
        profileDialog.addEventListener('cancel', event => { event.preventDefault(); closeProfileDialog(); });
        profileDialog.addEventListener('click', event => {
            const rect = profileDialog.getBoundingClientRect();
            if (event.target === profileDialog && (event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom)) closeProfileDialog();
        });
        profileDialog.addEventListener('close', releaseProfilePreview);
        document.getElementById('profileForm')?.addEventListener('submit', saveProfile);
        document.getElementById('profileAvatarInput')?.addEventListener('change', previewProfileAvatar);
    }

    // 登录欢迎卡片
    const welcomeDialog = document.getElementById('welcomeDialog');
    if (welcomeDialog) {
        welcomeDialog.addEventListener('cancel', event => { event.preventDefault(); closeWelcomeDialog(); });
        welcomeDialog.addEventListener('click', event => {
            const rect = welcomeDialog.getBoundingClientRect();
            if (event.target === welcomeDialog && (event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom)) closeWelcomeDialog();
        });
    }
    console.log(' 校园猫咪观察站已加载！');

    // 默认显示首页
    showSection('home');
    loadCats();
    document.getElementById('catForm').addEventListener('submit', saveCat);

    // 绑定导航链接
    document.querySelectorAll('.nav-link').forEach(link => {
        link.addEventListener('click', function(e) {
            e.preventDefault();
            const href = this.getAttribute('href');
            const sectionId = href.replace('#', '');
            showSection(sectionId);
        });
    });

    // Avi 界面精灵：点击小猫打开 AI 对话
    const aviSprite = document.getElementById('aviSprite');
    if (aviSprite) {
        Object.values(AVI_ART).forEach(src => { const image = new Image(); image.src = src; });
        aviSprite.addEventListener('click', toggleAviChat);
        aviSprite.addEventListener('pointerenter', wakeAviSprite);
        aviSprite.addEventListener('pointerleave', () => {
            if (!aviPanelIsOpen()) {
                setAviSprite(AVI_ART.sit);
                scheduleAviSleep();
            }
        });
        aviSprite.addEventListener('focus', wakeAviSprite);
        aviSprite.addEventListener('blur', () => {
            if (!aviPanelIsOpen()) {
                setAviSprite(AVI_ART.sit);
                scheduleAviSleep();
            }
        });
        document.addEventListener('keydown', event => {
            if (event.key === 'Escape' && aviPanelIsOpen()) closeAviChat(true);
        });
        initializeAviDragging();
        scheduleAviSleep();
    }

    // ==================== 照片预览 ====================
    const photoFileInput = document.getElementById('photoFile');
    if (photoFileInput) {
        photoFileInput.addEventListener('change', function(e) {
            const file = e.target.files[0];
            const preview = document.getElementById('imagePreview');

            if (file && preview) {
                // 检查文件类型
                if (!file.type.startsWith('image/')) {
                    alert(' 请选择图片文件！');
                    e.target.value = '';
                    preview.innerHTML = '';
                    return;
                }

                // 检查文件大小（10MB）
                if (file.size > 10 * 1024 * 1024) {
                    alert(' 图片大小不能超过10MB！');
                    e.target.value = '';
                    preview.innerHTML = '';
                    return;
                }

                // 显示预览
                const reader = new FileReader();
                reader.onload = function(e) {
                    preview.innerHTML = `
                        <img src="${e.target.result}" alt="预览">
                        <p style="margin-top: 10px; color: #999; font-size: 14px;">
                            文件大小: ${(file.size / 1024 / 1024).toFixed(2)} MB
                        </p>
                    `;
                };
                reader.readAsDataURL(file);
            }
        });
    }

    // ==================== 照片上传表单 ====================
    const uploadForm = document.getElementById('uploadForm');
    if (uploadForm) {
        uploadForm.addEventListener('submit', async function(e) {
            e.preventDefault();

            const fileInput = document.getElementById('photoFile');
            const description = document.getElementById('photoDescription').value.trim();
            const uploaderName = document.getElementById('uploaderName').value.trim();
            const submitBtn = document.getElementById('submitBtn');

            // 验证文件
            if (!fileInput || !fileInput.files[0]) {
                alert(' 请选择照片！');
                return;
            }

            // 构建表单数据
            const formData = new FormData();
            formData.append('file', fileInput.files[0]);
            formData.append('description', description || '');
            formData.append('uploaderName', uploaderName || '匿名');

            // 显示上传中状态
            const originalText = submitBtn.textContent;
            submitBtn.textContent = '上传中...';
            submitBtn.disabled = true;
            submitBtn.classList.add('uploading');

            try {
                console.log(' 开始上传照片...');

                const response = await apiFetch('/api/photos/upload', {
                    method: 'POST',
                    body: formData
                });

                const result = await response.json();
                console.log(' 上传结果:', result);

                if (result.success) {
                    // 成功提示
                    showSuccessMessage('上传成功！');
                    closeUploadModal();

                    // 如果当前在照片墙页面，重新加载
                    if (currentSection === 'gallery') {
                        loadGallery();
                    }
                } else {
                    alert(' 上传失败：' + (result.message || '未知错误'));
                }
            } catch (error) {
                console.error(' 上传失败:', error);
                alert(' 上传失败，请检查网络连接后重试');
            } finally {
                // 恢复按钮状态
                submitBtn.textContent = originalText;
                submitBtn.disabled = false;
                submitBtn.classList.remove('uploading');
            }
        });
    }

    // ==================== 模态框关闭事件 ====================

    // 点击模态框外部关闭
    window.addEventListener('click', function(event) {
        const modal = document.getElementById('uploadModal');
        if (event.target === modal) {
            closeUploadModal();
        }
    });

    // ESC 键关闭模态框
    document.addEventListener('keydown', function(event) {
        if (event.key === 'Escape') {
            const modal = document.getElementById('uploadModal');
            if (modal && modal.style.display === 'block') {
                closeUploadModal();
            }
        }
    });

    // ==================== 图片懒加载 ====================
    if ('IntersectionObserver' in window) {
        const imageObserver = new IntersectionObserver((entries, observer) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    const img = entry.target;
                    if (img.dataset.src) {
                        img.src = img.dataset.src;
                        img.classList.add('loaded');
                        observer.unobserve(img);
                    }
                }
            });
        });

        document.querySelectorAll('img[data-src]').forEach(img => {
            imageObserver.observe(img);
        });
    }

    // ==================== 平滑滚动 ====================
    document.querySelectorAll('a[href^="#"]').forEach(anchor => {
        anchor.addEventListener('click', function(e) {
            const href = this.getAttribute('href');
            if (href === '#' || href.startsWith('#home') || href.startsWith('#cats') ||
                href.startsWith('#map') || href.startsWith('#gallery')) {
                // 这些是页面切换，不需要滚动
                return;
            }

            e.preventDefault();
            const target = document.querySelector(href);
            if (target) {
                target.scrollIntoView({
                    behavior: 'smooth',
                    block: 'start'
                });
            }
        });
    });

    showWelcomeIfNeeded();
    console.log(' 所有功能初始化完成');
});

// ==================== 工具函数 ====================

// 防抖函数
function debounce(func, wait) {
    let timeout;
    return function executedFunction(...args) {
        const later = () => {
            clearTimeout(timeout);
            func(...args);
        };
        clearTimeout(timeout);
        timeout = setTimeout(later, wait);
    };
}

// 节流函数
function throttle(func, limit) {
    let inThrottle;
    return function(...args) {
        if (!inThrottle) {
            func.apply(this, args);
            inThrottle = true;
            setTimeout(() => inThrottle = false, limit);
        }
    };
}

// ==================== 性能优化 ====================

// 优化滚动性能
let ticking = false;
window.addEventListener('scroll', function() {
    if (!ticking) {
        window.requestAnimationFrame(function() {
            // 这里可以添加滚动相关的处理
            ticking = false;
        });
        ticking = true;
    }
});

console.log(' script.js 加载完成');
