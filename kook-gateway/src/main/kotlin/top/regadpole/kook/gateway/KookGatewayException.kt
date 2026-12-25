// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import top.regadpole.kook.KookException

/** 网关层的错误：握手失败、zlib 流错位、连接超时等。 */
public class KookGatewayException(
    message: String,
    cause: Throwable? = null,
) : KookException(message, cause)
