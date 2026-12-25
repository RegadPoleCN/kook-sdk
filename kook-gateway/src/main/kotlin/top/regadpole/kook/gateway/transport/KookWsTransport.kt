// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway.transport

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

/** 一帧 WebSocket 数据。KOOK 只发文本与二进制两种。 */
public sealed interface KookWsFrame {
    /** 文本帧。compress=0 时事件走这里。 */
    public data class Text(public val text: String) : KookWsFrame

    /** 二进制帧。compress=1 时事件走这里，载荷是 zlib deflate 后的字节。 */
    public data class Binary(public val bytes: ByteArray) : KookWsFrame {
        // ByteArray 的 equals 是引用比较，data class 自动生成的那份不可用。
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Binary) return false
            return bytes.contentEquals(other.bytes)
        }

        override fun hashCode(): Int = bytes.contentHashCode()

        override fun toString(): String = "Binary(" + bytes.size + " bytes)"
    }
}

/**
 * WebSocket 抽象。
 *
 * 和 HTTP 一样抽一层，理由也一样：OkHttp 的 `WebSocket` 是回调式 API，
 * 直接铺到状态机里会把 `onFailure` 的线程模型泄漏到业务代码。
 * 抽成回调接口后，换实现（例如 JDK 11 的 `java.net.http.WebSocket`）不影响状态机。
 */
public interface KookWsTransport {

    /**
     * 发起连接。返回的句柄用于发送与关闭。
     *
     * **回调可能在任意线程触发**，实现方必须把回调原样转交给 [listener]，
     * 不得在里面做业务处理。
     */
    public fun connect(url: String, listener: KookWsListener): KookWsConnection

    /** 释放传输层资源。默认空实现，OkHttp 实现会关掉自己的 dispatcher。 */
    public fun close() {}
}

/** 连接事件回调。网关状态机是唯一消费者。 */
public interface KookWsListener {
    /** 连接建立。 */
    public fun onOpen()

    /** 收到一帧。 */
    public fun onFrame(frame: KookWsFrame)

    /** 连接关闭。[code] 是 WebSocket 关闭码。 */
    public fun onClosed(code: Int, reason: String)

    /** 传输层失败（网络断开、TLS 错误）。之后不会再有回调。 */
    public fun onFailure(cause: Throwable)
}

/** 一条已建立的连接。 */
public interface KookWsConnection {
    /** 发送文本帧。 */
    public fun send(text: String): Boolean

    /** 主动关闭。可重复调用。 */
    public fun close(code: Int = 1000, reason: String = "")
}

/**
 * 默认实现：OkHttp 5 的 WebSocket。
 *
 * 复用与 HTTP 相同的 `OkHttpClient` 类型但不共享实例——网关连接是长连接，
 * 需要独立的 pingInterval 与更宽松的读超时，混用会把 HTTP 的 30s 读超时带进来。
 */
public class OkHttpWsTransport(
    private val client: OkHttpClient = defaultClient(),
) : KookWsTransport {

    public companion object {
        /**
         * 网关专用的客户端。
         *
         * `pingInterval` 必须为 0：KOOK 的心跳是应用层的 JSON PING（信令 2），
         * 用协议层 ping 帧代替不了，反而会干扰服务端的连接判定。
         */
        public fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .pingInterval(0, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    override fun connect(url: String, listener: KookWsListener): KookWsConnection {
        val request = Request.Builder().url(url).build()
        val socket = client.newWebSocket(request, Bridge(listener))
        return object : KookWsConnection {
            override fun send(text: String): Boolean = socket.send(text)

            override fun close(code: Int, reason: String) {
                socket.close(code, reason)
            }
        }
    }

    override fun close() {
        client.dispatcher.executorService.shutdown()
        client.connectionPool.evictAll()
    }

    private class Bridge(private val listener: KookWsListener) : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            listener.onOpen()
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            listener.onFrame(KookWsFrame.Text(text))
        }

        override fun onMessage(webSocket: WebSocket, bytes: okio.ByteString) {
            listener.onFrame(KookWsFrame.Binary(bytes.toByteArray()))
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            // 回一个 close 完成握手，然后让 onClosed 走正常路径。
            webSocket.close(code, reason)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            listener.onClosed(code, reason)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            listener.onFailure(t)
        }
    }
}
