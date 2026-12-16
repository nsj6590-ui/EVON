"use strict";

// 좌표 유효성 검사
function readCoordinates(lat, lng) {

    if (lat == null || lng == null ||
        !String(lat).trim() ||
        !String(lng).trim()) return null;

    lat = Number(lat);
    lng = Number(lng);

    if (!Number.isFinite(lat) || Math.abs(lat) > 90 ||
        !Number.isFinite(lng) || Math.abs(lng) > 180)
        return null;

    return { lat, lng };
}

// 사용자 현재 위치 조회
function getCurrentCoordinates() {

    return new Promise((resolve, reject) => {

        const fail = () =>
            reject(new Error("현재 위치를 확인할 수 없습니다."));

        if (!navigator.geolocation) return fail();

        navigator.geolocation.getCurrentPosition(position => {

            const coords = readCoordinates(
                position.coords.latitude,
                position.coords.longitude
            );

            if (coords) resolve(coords);
            else fail();

        }, fail, { timeout: 10000 });
    });
}