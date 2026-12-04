package com.vietzhong.offline.data

data class TravelPhrase(
    val category: String,
    val vietnamese: String,
    val chinese: String,
    val pinyin: String
)

object PhrasebookData {
    val categories = listOf(
        "Tất cả",
        "Cơ bản",
        "Sân bay & Nhập cảnh",
        "Khách sạn",
        "Ăn uống",
        "Thanh toán",
        "Đi lại & Hỏi đường",
        "Mua sắm & Mặc cả",
        "Khẩn cấp"
    )

    val phrases = listOf(
        // Cơ bản
        TravelPhrase("Cơ bản", "Xin chào", "你好", "Nǐ hǎo"),
        TravelPhrase("Cơ bản", "Cảm ơn bạn", "谢谢你", "Xièxie nǐ"),
        TravelPhrase("Cơ bản", "Xin lỗi / Làm phiền", "不好意思", "Bù hǎoyìsi"),
        TravelPhrase("Cơ bản", "Tôi là người Việt Nam, không biết tiếng Trung", "我是越南人，不会说中文", "Wǒ shì Yuènán rén, bú huì shuō Zhōngwén"),
        TravelPhrase("Cơ bản", "Bạn có thể nói chậm một chút không?", "请你说慢一点", "Qǐng nǐ shuō màn yìdiǎn"),
        TravelPhrase("Cơ bản", "Nhà vệ sinh ở đâu vậy?", "请问洗手间在哪里？", "Qǐngwèn xǐshǒujiān zài nǎlǐ?"),
        TravelPhrase("Cơ bản", "Mật khẩu Wi-Fi là gì?", "Wi-Fi密码是多少？", "Wi-Fi mìmǎ shì duōshao?"),

        // Sân bay & Nhập cảnh
        TravelPhrase("Sân bay & Nhập cảnh", "Tôi đến du lịch", "我是来旅游的", "Wǒ shì lái lǚyóu de"),
        TravelPhrase("Sân bay & Nhập cảnh", "Quầy làm thủ tục ở đâu?", "值机柜台在哪里？", "Zhíjī guìtái zài nǎlǐ?"),
        TravelPhrase("Sân bay & Nhập cảnh", "Cổng lên máy bay ở đâu?", "登机口在哪里？", "Dēngjīkǒu zài nǎlǐ?"),
        TravelPhrase("Sân bay & Nhập cảnh", "Chỗ lấy hành lý ở đâu?", "行李提取处在哪里？", "Xínglǐ tíqǔchù zài nǎlǐ?"),
        TravelPhrase("Sân bay & Nhập cảnh", "Tôi muốn mua SIM điện thoại", "我想买一张电话卡", "Wǒ xiǎng mǎi yì zhāng diànhuàkǎ"),

        // Khách sạn
        TravelPhrase("Khách sạn", "Tôi đã đặt phòng trước rồi", "我提前订好房间了", "Wǒ tíqián dìng hǎo fángjiān le"),
        TravelPhrase("Khách sạn", "Đây là hộ chiếu của tôi", "这是我的护照", "Zhè shì wǒ de hùzhào"),
        TravelPhrase("Khách sạn", "Tôi có thể gửi hành lý ở đây không?", "我可以先把行李寄存在这里吗？", "Wǒ kěyǐ xiān bǎ xínglǐ jìcún zài zhèlǐ ma?"),
        TravelPhrase("Khách sạn", "Mấy giờ trả phòng?", "几点退房？", "Jǐ diǎn tuìfáng?"),
        TravelPhrase("Khách sạn", "Phòng không có nước nóng", "房间没有热水", "Fángjiān méiyǒu rèshuǐ"),
        TravelPhrase("Khách sạn", "Cho tôi xin thêm một chiếc gối", "请再给我一个枕头", "Qǐng zài gěi wǒ yí gè zhěntou"),

        // Ăn uống
        TravelPhrase("Ăn uống", "Cho tôi xem thực đơn (có hình ảnh)", "请给我看有图片的菜单", "Qǐng gěi wǒ kàn yǒu túpiàn de càidān"),
        TravelPhrase("Ăn uống", "Tôi muốn gọi món này", "我要点这个菜", "Wǒ yào diǎn zhège cài"),
        TravelPhrase("Ăn uống", "Không cay / Ít cay thôi nhé", "不要辣 / 微辣就好", "Bú yào là / Wēi là jiù hǎo"),
        TravelPhrase("Ăn uống", "Không bỏ rau mùi (ngò)", "不要香菜", "Bú yào xiāngcài"),
        TravelPhrase("Ăn uống", "Không bỏ bột ngọt (mì chính)", "不要味精", "Bú yào wèijīng"),
        TravelPhrase("Ăn uống", "Tôi không ăn được thịt bò / hải sản", "我不吃牛肉 / 海鲜", "Wǒ bù chī niúròu / hǎixiān"),
        TravelPhrase("Ăn uống", "Cho tôi một chai nước lọc lạnh", "请给我一瓶冰矿泉水", "Qǐng gěi wǒ yì píng bīng kuàngquánshuǐ"),
        TravelPhrase("Ăn uống", "Gói mang về giúp tôi", "请帮我打包", "Qǐng bāng wǒ dǎbāo"),
        TravelPhrase("Ăn uống", "Tính tiền giúp tôi", "请买单", "Qǐng mǎidān"),

        // Thanh toán
        TravelPhrase("Thanh toán", "Tôi có thể trả bằng Alipay / WeChat không?", "可以用支付宝或微信付款吗？", "Kěyǐ yòng Zhīfùbǎo huò Wēixìn fùkuǎn ma?"),
        TravelPhrase("Thanh toán", "Tôi trả bằng tiền mặt được không?", "我可以用现金付款吗？", "Wǒ kěyǐ yòng xiànjīn fùkuǎn ma?"),
        TravelPhrase("Thanh toán", "Đưa tôi quét mã QR của bạn", "我扫你的二维码", "Wǒ sǎo nǐ de èrwéimǎ"),
        TravelPhrase("Thanh toán", "Mã thanh toán của tôi đây", "这是我的付款码", "Zhè shì wǒ de fùkuǎnmǎ"),

        // Đi lại & Hỏi đường
        TravelPhrase("Đi lại & Hỏi đường", "Hãy chở tôi đến địa chỉ này", "请送我去这个地址", "Qǐng sòng wǒ qù zhège dìzhǐ"),
        TravelPhrase("Đi lại & Hỏi đường", "Ga tàu điện ngầm gần nhất ở đâu?", "最近的地铁站在哪里？", "Zuìjìn de dìtiězhàn zài nǎlǐ?"),
        TravelPhrase("Đi lại & Hỏi đường", "Đi thẳng rồi rẽ trái / rẽ phải", "一直走然后左转 / 右转", "Yìzhí zǒu ránhòu zuǒzhuǎn / yòuzhuǎn"),
        TravelPhrase("Đi lại & Hỏi đường", "Bao xa nữa thì tới nơi?", "还有多远到？", "Hái yǒu duō yuǎn dào?"),
        TravelPhrase("Đi lại & Hỏi đường", "Xin dừng xe ở phía trước giúp tôi", "请在前面停车", "Qǐng zài qiánmiàn tíngchē"),
        TravelPhrase("Đi lại & Hỏi đường", "Mở cốp xe giúp tôi", "请帮我开一下后备箱", "Qǐng bāng wǒ kāi yíxià hòubèixiāng"),

        // Mua sắm & Mặc cả
        TravelPhrase("Mua sắm & Mặc cả", "Cái này bao nhiêu tiền?", "这个多少钱？", "Zhège duōshao qián?"),
        TravelPhrase("Mua sắm & Mặc cả", "Đắt quá, bớt một chút được không?", "太贵了，便宜一点可以吗？", "Tài guì le, piányi yìdiǎn kěyǐ ma?"),
        TravelPhrase("Mua sắm & Mặc cả", "Có cỡ lớn hơn / nhỏ hơn không?", "有大一点 / 小一点的吗？", "Yǒu dà yìdiǎn / xiǎo yìdiǎn de ma?"),
        TravelPhrase("Mua sắm & Mặc cả", "Tôi chỉ xem qua thôi, cảm ơn", "我先看看，谢谢", "Wǒ xiān kànkan, xièxie"),
        TravelPhrase("Mua sắm & Mặc cả", "Cho tôi xin túi đựng", "请给我一个袋子", "Qǐng gěi wǒ yí gè dàizi"),

        // Khẩn cấp
        TravelPhrase("Khẩn cấp", "Cứu tôi với! / Làm ơn giúp tôi!", "救命！/ 请帮帮我！", "Jiùmìng! / Qǐng bāngbang wǒ!"),
        TravelPhrase("Khẩn cấp", "Tôi bị lạc đường rồi", "我迷路了", "Wǒ mílù le"),
        TravelPhrase("Khẩn cấp", "Hiệu thuốc gần nhất ở đâu?", "最近的药店在哪里？", "Zuìjìn de yàodiàn zài nǎlǐ?"),
        TravelPhrase("Khẩn cấp", "Bệnh viện ở đâu?", "医院在哪里？", "Yīyuàn zài nǎlǐ?"),
        TravelPhrase("Khẩn cấp", "Tôi bị đau bụng / sốt", "我肚子疼 / 发烧了", "Wǒ dùzi téng / fāshāo le"),
        TravelPhrase("Khẩn cấp", "Hãy gọi cảnh sát (110) giúp tôi", "请帮我报警（110）", "Qǐng bāng wǒ bàojǐng (110)")
    )
}
