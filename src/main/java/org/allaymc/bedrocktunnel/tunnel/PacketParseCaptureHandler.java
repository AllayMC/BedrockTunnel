package org.allaymc.bedrocktunnel.tunnel;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.util.AttributeKey;
import org.allaymc.bedrocktunnel.capture.FlowDirection;
import org.cloudburstmc.protocol.bedrock.netty.BedrockPacketWrapper;

final class PacketParseCaptureHandler extends ChannelInboundHandlerAdapter {
    static final String PRE_CODEC_NAME = "bedrock-tunnel-raw-packet-capture";
    static final String POST_CODEC_NAME = "bedrock-tunnel-parse-success-capture";
    private static final AttributeKey<byte[]> RAW_PACKET = AttributeKey.valueOf("bedrock-tunnel-raw-packet");

    private final TunnelController controller;
    private final TunnelRuntime runtime;
    private final FlowDirection direction;
    private final boolean captureRaw;

    PacketParseCaptureHandler(TunnelController controller, TunnelRuntime runtime, FlowDirection direction, boolean captureRaw) {
        this.controller = controller;
        this.runtime = runtime;
        this.direction = direction;
        this.captureRaw = captureRaw;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object message) throws Exception {
        if (captureRaw && message instanceof ByteBuf buffer) {
            ctx.channel().attr(RAW_PACKET).set(ByteBufUtil.getBytes(buffer, buffer.readerIndex(), buffer.readableBytes(), true));
        } else if (!captureRaw && message instanceof BedrockPacketWrapper) {
            ctx.channel().attr(RAW_PACKET).set(null);
        }
        ctx.fireChannelRead(message);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        if (!captureRaw) {
            byte[] rawBytes = ctx.channel().attr(RAW_PACKET).getAndSet(null);
            if (rawBytes != null && rawBytes.length > 0) {
                controller.handlePacketParseError(runtime, direction, rawBytes, cause);
            }
        }
        ctx.fireExceptionCaught(cause);
    }
}

