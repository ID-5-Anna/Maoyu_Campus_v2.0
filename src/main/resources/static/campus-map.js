// AMap JS API 2.0; private security code is added by the backend proxy.
let campusMap = null;
let campusLocation = null;
let campusMapLoading = false;
let amapSdkPromise = null;
let campusCatMarkers = [];
let campusSpotMarkers = [];

async function mapJson(url) {
    const response = await apiFetch(url);
    if (!response.ok) {
        if (url.endsWith('/campus')) throw new Error('校园定位失败：请检查 AMAP_WEB_KEY、Web服务权限和后端网络，然后重启服务。');
        throw new Error('地图配置读取失败，请确认后端已启动。');
    }
    return response.json();
}

function loadAmapSdk(key) {
    if (window.AMap) return Promise.resolve(window.AMap);
    if (amapSdkPromise) return amapSdkPromise;
    window._AMapSecurityConfig = {serviceHost: `${location.origin}/_AMapService`};
    amapSdkPromise = new Promise((resolve, reject) => {
        const script = document.createElement('script');
        let timer;
        const fail = () => {
            clearTimeout(timer); script.remove(); amapSdkPromise = null;
            reject(new Error('高德地图加载失败，请检查网络、前端 Key、对应安全密钥和域名白名单。'));
        };
        timer = setTimeout(fail, 20000);
        script.src = `https://webapi.amap.com/maps?v=2.0&key=${encodeURIComponent(key)}&plugin=AMap.Scale,AMap.ToolBar`;
        script.onload = () => {
            if (!window.AMap) { fail(); return; }
            clearTimeout(timer); resolve(window.AMap);
        };
        script.onerror = fail;
        document.head.append(script);
    });
    return amapSdkPromise;
}

async function updateCampusCatMarkers() {
    if (!campusMap || !campusLocation) return;
    const records = await mapJson('/api/cats');
    campusMap.remove(campusCatMarkers);
    campusCatMarkers = [];
    let skipped = 0;
    records.forEach(cat => {
        const lng = cat.longitude, lat = cat.latitude;
        // Do not plot legacy Beijing sample coordinates or invent a cat's position.
        if (typeof lng !== 'number' || typeof lat !== 'number' ||
            Math.abs(lng - campusLocation.longitude) > 0.035 || Math.abs(lat - campusLocation.latitude) > 0.025) {
            skipped++; return;
        }
        const marker = new AMap.Marker({position: [lng, lat], title: cat.name});
        const label = document.createElement('span'); label.textContent = ` ${cat.name}`;
        marker.setLabel({content: escapeHtml(label.textContent), direction: 'top'});
        marker.on('click', () => {
            const content = document.createElement('div');
            const name = document.createElement('strong'); name.textContent = cat.name;
            const details = document.createElement('p');
            details.textContent = `${cat.locationName || '位置未填写'} ·  ${cat.popularity || 0}`;
            content.append(name, details);
            new AMap.InfoWindow({content, offset: new AMap.Pixel(0, -24)}).open(campusMap, marker.getPosition());
        });
        campusCatMarkers.push(marker);
    });
    campusMap.add(campusCatMarkers);
    document.getElementById('mapStatus').textContent = '校园猫咪地图 · 已标注 3 处喵出没地点；5 只猫咪的实时位置待完善。';
}

async function initCampusMap(recenter = false) {
    if (campusMapLoading) return;
    campusMapLoading = true;
    const status = document.getElementById('mapStatus');
    try {
        if (!campusMap) {
            status.textContent = '正在加载中北校区地图...';
            const config = await mapJson('/api/map/config');
            if (!config.configured) throw new Error('请在项目 .env 填写 AMAP_JS_KEY、AMAP_JS_SECURITY_CODE、AMAP_WEB_KEY 后重启服务。');
            campusLocation = await mapJson('/api/map/campus');
            await loadAmapSdk(config.jsKey);
            campusMap = new AMap.Map('campusMap', {
                center: [campusLocation.longitude, campusLocation.latitude], zoom: 17,
                viewMode: '2D', resizeEnable: true
            });
            campusMap.addControl(new AMap.Scale());
            campusMap.addControl(new AMap.ToolBar());
            new AMap.Marker({map: campusMap, position: [campusLocation.longitude, campusLocation.latitude], title: config.campusName});

        }
        window.dispatchEvent(new Event('resize'));
        if (recenter) campusMap.setZoomAndCenter(17, [campusLocation.longitude, campusLocation.latitude]);
        await updateCampusCatMarkers();
        await updateCampusSpots();
    } catch (error) {
        status.textContent = error.message || '地图加载失败，请点击猫爪返回按钮重试。';
    } finally { campusMapLoading = false; }
}

async function updateCampusSpots() {
    const list = document.getElementById('campusSpotList');
    list.replaceChildren();
    try {
        const spots = await mapJson('/api/map/spots');
        campusMap.remove(campusSpotMarkers); campusSpotMarkers = [];
        spots.forEach(spot => {
            const item = document.createElement('li');
            item.textContent = ` ${spot.name}${spot.resolved ? '' : '（地点暂未匹配）'}`;
            list.append(item);
            if (!spot.resolved) return;
            const label = document.createElement('span'); label.textContent = ` ${spot.name}`;
            const marker = new AMap.Marker({position: [spot.longitude, spot.latitude], title: spot.name});
            marker.setLabel({content: escapeHtml(label.textContent), direction: 'top'});
            marker.on('click', () => {
                const content = document.createElement('div');
                const title = document.createElement('strong'); title.textContent = spot.name;
                const text = document.createElement('p'); text.textContent = '猫咪常出没地点 · 来这里偶遇校园猫咪吧';
                content.append(title, text);
                new AMap.InfoWindow({content, offset: new AMap.Pixel(0, -24)}).open(campusMap, marker.getPosition());
            });
            item.tabIndex = 0; item.setAttribute('role', 'button');
            const focus = () => { campusMap.setZoomAndCenter(18, [spot.longitude, spot.latitude]); marker.emit('click', {}); };
            item.onclick = focus;
            item.onkeydown = event => { if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); focus(); } };
            campusSpotMarkers.push(marker);
        });
        campusMap.add(campusSpotMarkers);
    } catch (error) {
        const item = document.createElement('li'); item.textContent = '常出没地点暂时加载失败，可点击猫爪返回按钮重新加载。'; list.append(item);
    }
}

function pullCampusMap(button) {
    button.classList.remove('is-pulled');
    requestAnimationFrame(() => button.classList.add('is-pulled'));
    setTimeout(() => button.classList.remove('is-pulled'), 650);
    initCampusMap(true);
}
