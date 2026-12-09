package com.example.resource_service.service;

final class TestMp3 {

    private TestMp3() {
    }

    static byte[] frame() {
        byte[] frame = new byte[417];
        frame[0] = (byte) 0xff;
        frame[1] = (byte) 0xfb;
        frame[2] = (byte) 0x90;
        frame[3] = 0x64;
        return frame;
    }
}
