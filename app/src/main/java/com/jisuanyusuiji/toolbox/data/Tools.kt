package com.jisuanyusuiji.toolbox.data

import androidx.compose.runtime.Composable
import com.jisuanyusuiji.toolbox.R
import com.jisuanyusuiji.toolbox.tools.lab.*
import com.jisuanyusuiji.toolbox.tools.calc.AnnuityTool
import com.jisuanyusuiji.toolbox.tools.calc.AsciiTool
import com.jisuanyusuiji.toolbox.tools.calc.Base64Tool
import com.jisuanyusuiji.toolbox.tools.calc.BaseConverterTool
import com.jisuanyusuiji.toolbox.tools.calc.BasicCalculatorTool
import com.jisuanyusuiji.toolbox.tools.calc.CasioCalculatorTool
import com.jisuanyusuiji.toolbox.tools.calc.CasioProTool
import com.jisuanyusuiji.toolbox.tools.calc.ColorPickerTool
import com.jisuanyusuiji.toolbox.tools.calc.DateTimeCalculatorTool
import com.jisuanyusuiji.toolbox.tools.calc.DepositInterestTool
import com.jisuanyusuiji.toolbox.tools.calc.EquationTool
import com.jisuanyusuiji.toolbox.tools.calc.FractionTool
import com.jisuanyusuiji.toolbox.tools.calc.GeometryTool
import com.jisuanyusuiji.toolbox.tools.calc.GeometryProTool
import com.jisuanyusuiji.toolbox.tools.calc.HashTool
import com.jisuanyusuiji.toolbox.tools.calc.IpSubnetTool
import com.jisuanyusuiji.toolbox.tools.calc.LedResistorTool
import com.jisuanyusuiji.toolbox.tools.calc.MatrixTool
import com.jisuanyusuiji.toolbox.tools.calc.MortgageTool
import com.jisuanyusuiji.toolbox.tools.calc.RatioTool
import com.jisuanyusuiji.toolbox.tools.calc.ResistorColorTool
import com.jisuanyusuiji.toolbox.tools.calc.RmbTool
import com.jisuanyusuiji.toolbox.tools.calc.ScientificCalculatorTool
import com.jisuanyusuiji.toolbox.tools.calc.UnitConverterTool
import com.jisuanyusuiji.toolbox.tools.calc.UrlCodecTool
import com.jisuanyusuiji.toolbox.tools.extra.AaSplitTool
import com.jisuanyusuiji.toolbox.tools.extra.BmiTool
import com.jisuanyusuiji.toolbox.tools.extra.CompassTool
import com.jisuanyusuiji.toolbox.tools.extra.FlashlightTool
import com.jisuanyusuiji.toolbox.tools.extra.FuelConsumptionTool
import com.jisuanyusuiji.toolbox.tools.extra.GanzhiTool
import com.jisuanyusuiji.toolbox.tools.extra.IdPhotoTool
import com.jisuanyusuiji.toolbox.tools.extra.ImageCompressTool
import com.jisuanyusuiji.toolbox.tools.extra.ImageCropTool
import com.jisuanyusuiji.toolbox.tools.extra.ImageFormatConvertTool
import com.jisuanyusuiji.toolbox.tools.extra.ImageResizeTool
import com.jisuanyusuiji.toolbox.tools.extra.ImageStitchTool
import com.jisuanyusuiji.toolbox.tools.extra.LongImageToPdfTool
import com.jisuanyusuiji.toolbox.tools.extra.LunarCalendarTool
import com.jisuanyusuiji.toolbox.tools.extra.MirrorTool
import com.jisuanyusuiji.toolbox.tools.extra.NotesTool
import com.jisuanyusuiji.toolbox.tools.extra.PdfToLongImageTool
import com.jisuanyusuiji.toolbox.tools.extra.PptToImagesTool
import com.jisuanyusuiji.toolbox.tools.extra.ImagesToPptTool
import com.jisuanyusuiji.toolbox.tools.extra.QrCodeTool
import com.jisuanyusuiji.toolbox.tools.extra.RecorderTool
import com.jisuanyusuiji.toolbox.tools.extra.VideoEditTool
import com.jisuanyusuiji.toolbox.tools.extra.VideoToAudioTool
import com.jisuanyusuiji.toolbox.tools.extra.VideoToGifTool
import com.jisuanyusuiji.toolbox.tools.extra.WordToPdfTool
import com.jisuanyusuiji.toolbox.tools.extra.ZipCompressTool
import com.jisuanyusuiji.toolbox.tools.extra.ZipExtractTool
import com.jisuanyusuiji.toolbox.tools.graph.FunctionGraphTool
import com.jisuanyusuiji.toolbox.tools.graph.ResearchPlotTool
import com.jisuanyusuiji.toolbox.tools.graph.Surface3DTool
import com.jisuanyusuiji.toolbox.tools.probability.ProbabilityTool
import com.jisuanyusuiji.toolbox.tools.vocab.VocabTool
import com.jisuanyusuiji.toolbox.tools.knowledge.ConstantsTool
import com.jisuanyusuiji.toolbox.tools.knowledge.FormulaTool
import com.jisuanyusuiji.toolbox.tools.knowledge.ShortcutTool
import com.jisuanyusuiji.toolbox.tools.random.CoinFlipTool
import com.jisuanyusuiji.toolbox.tools.random.DiceTool
import com.jisuanyusuiji.toolbox.tools.random.GachaTool
import com.jisuanyusuiji.toolbox.tools.random.ListShuffleTool
import com.jisuanyusuiji.toolbox.tools.random.LotteryTool
import com.jisuanyusuiji.toolbox.tools.random.LuckyWheelTool
import com.jisuanyusuiji.toolbox.tools.random.MultiSelectTool
import com.jisuanyusuiji.toolbox.tools.random.RandomNumberTool
import com.jisuanyusuiji.toolbox.tools.random.RandomPickerTool
import com.jisuanyusuiji.toolbox.tools.random.SlotMachineTool
import com.jisuanyusuiji.toolbox.tools.text.CaseConvertTool
import com.jisuanyusuiji.toolbox.tools.text.FindReplaceTool
import com.jisuanyusuiji.toolbox.tools.text.PasswordTool
import com.jisuanyusuiji.toolbox.tools.text.SplitMergeTool
import com.jisuanyusuiji.toolbox.tools.text.TextCountTool
import com.jisuanyusuiji.toolbox.tools.text.TextDedupeTool
import com.jisuanyusuiji.toolbox.tools.text.TextSortTool
import com.jisuanyusuiji.toolbox.tools.text.WhitespaceTool
import com.jisuanyusuiji.toolbox.tools.text.ZhConvertTool

enum class ToolCategory(val title: String) {
    RANDOM("随机工具"),
    MEDIA("影音与图像"),
    CALC("计算与转换"),
    GRAPH("函数绘图"),
    TEXT("文本与编码"),
    KNOWLEDGE("图鉴查询"),
    EXTRA("实用工具")
}

class ToolDef(
    val id: String,
    val name: String,
    val desc: String,
    val iconRes: Int,
    val category: ToolCategory,
    val screen: @Composable () -> Unit
)

object ToolRegistry {

    val all: List<ToolDef> = listOf(
        // ---------- 随机工具 ----------
        ToolDef("dice", "多面骰子", "D4~D100、多骰同掷、优势/劣势、自定义面数", R.drawable.art_dice, ToolCategory.RANDOM) { DiceTool() },
        ToolDef("wheel", "幸运转盘", "自定义条目与权重、抽中移除、模板保存", R.drawable.art_wheel, ToolCategory.RANDOM) { LuckyWheelTool() },
        ToolDef("picker", "随机点名器", "批量名单、可/不可重复抽取、记录导出", R.drawable.art_picker, ToolCategory.RANDOM) { RandomPickerTool() },
        ToolDef("random_number", "随机数生成器", "整数与定精度小数、无重复抽样", R.drawable.art_random_number, ToolCategory.RANDOM) { RandomNumberTool() },
        ToolDef("coin", "抛硬币模拟器", "正反面动画、连续抛掷与统计", R.drawable.art_coin, ToolCategory.RANDOM) { CoinFlipTool() },
        ToolDef("lottery", "抽签筒", "摇签、签文解读和记录", R.drawable.art_lottery, ToolCategory.RANDOM) { LotteryTool() },
        ToolDef("shuffle", "列表打乱器", "多行文本一键打乱、随机分组排序", R.drawable.art_shuffle, ToolCategory.RANDOM) { ListShuffleTool() },
        ToolDef("multi_select", "多项随机选择", "输入多个选项，一次选出 N 个结果", R.drawable.art_multi_select, ToolCategory.RANDOM) { MultiSelectTool() },
        ToolDef("gacha", "抽卡模拟器", "自定义卡池概率、本地配置、抽卡统计", R.drawable.art_gacha, ToolCategory.RANDOM) { GachaTool() },
        ToolDef("slot_machine", "老虎机", "三个相同才停，符号样本空间可编辑", R.drawable.art_slot_machine, ToolCategory.RANDOM) { SlotMachineTool() },

        // ---------- 计算与转换 ----------
        ToolDef("basic_calc", "基础计算器", "四则运算、括号、百分号、计算历史", R.drawable.art_basic_calc, ToolCategory.CALC) { BasicCalculatorTool() },
        ToolDef("scientific_calc", "科学计算器", "三角函数、对数、指数、根号、阶乘、复数", R.drawable.art_scientific_calc, ToolCategory.CALC) { ScientificCalculatorTool() },
        ToolDef("casio_calc", "全能科学计算器", "卡西欧式科学键盘、方程、分析、变量与绘图", R.drawable.art_casio_calc, ToolCategory.CALC) { CasioCalculatorTool() },
        ToolDef("casio_pro", "统计与工程计算", "统计回归/函数表格/常量表/单位换算/向量/不等式/变量存储", R.drawable.art_casio_pro, ToolCategory.CALC) { CasioProTool() },
        ToolDef("unit_converter", "通用单位换算器", "14 类单位实时换算、对调和多单位对照", R.drawable.art_unit_converter, ToolCategory.CALC) { UnitConverterTool() },
        ToolDef("base_converter", "进制转换工具", "二/八/十/十六进制互转，支持小数", R.drawable.art_base_converter, ToolCategory.CALC) { BaseConverterTool() },
        ToolDef("date_calc", "日期时间计算器", "日期间隔、N 天前后、工作日、倒计时", R.drawable.art_date_calc, ToolCategory.CALC) { DateTimeCalculatorTool() },
        ToolDef("deposit", "金融存款利息", "定期/活期利息、单利复利", R.drawable.art_deposit, ToolCategory.CALC) { DepositInterestTool() },
        ToolDef("mortgage", "房贷计算器", "等额本息 / 等额本金", R.drawable.art_mortgage, ToolCategory.CALC) { MortgageTool() },
        ToolDef("annuity", "复利年金计算器", "复利终值、年金终值、年金现值", R.drawable.art_annuity, ToolCategory.CALC) { AnnuityTool() },
        ToolDef("matrix", "矩阵计算器", "行列式、求逆、转置、秩、行最简、解方程组", R.drawable.art_matrix, ToolCategory.CALC) { MatrixTool() },
        ToolDef("equation", "方程求解器", "多项式、方程组、指数与对数方程", R.drawable.art_equation, ToolCategory.CALC) { EquationTool() },
        ToolDef("fraction", "分数计算器", "分数四则运算、约分、假分数/带分数", R.drawable.art_fraction, ToolCategory.CALC) { FractionTool() },
        ToolDef("geometry", "几何计算器", "18 种平面/立体图形，面积体积内切圆外接圆", R.drawable.art_geometry, ToolCategory.CALC) { GeometryProTool() },
        ToolDef("ratio", "比例计算器", "A:B=C:D 求解未知项", R.drawable.art_ratio, ToolCategory.CALC) { RatioTool() },
        ToolDef("resistor_color", "电阻色环计算器", "色环读阻值、阻值反查色环", R.drawable.art_resistor_color, ToolCategory.CALC) { ResistorColorTool() },
        ToolDef("led_resistor", "LED 限流电阻", "计算限流电阻与功率", R.drawable.art_led_resistor, ToolCategory.CALC) { LedResistorTool() },
        ToolDef("ip_subnet", "IP 子网计算器", "子网掩码、网段、可用主机本地计算", R.drawable.art_ip_subnet, ToolCategory.CALC) { IpSubnetTool() },
        ToolDef("hash", "哈希计算器", "本地计算 MD5、SHA1、SHA256", R.drawable.art_hash, ToolCategory.CALC) { HashTool() },
        ToolDef("ascii", "ASCII 码互查", "字符 ↔ ASCII 码、常用码表", R.drawable.art_ascii, ToolCategory.CALC) { AsciiTool() },
        ToolDef("rmb", "数字转财务大写", "阿拉伯数字转人民币大写金额", R.drawable.art_rmb, ToolCategory.CALC) { RmbTool() },

        // ---------- 文本与编码 ----------
        ToolDef("base64", "Base64 编码/解码", "本地文本 Base64 互转", R.drawable.art_base64, ToolCategory.TEXT) { Base64Tool() },
        ToolDef("url_codec", "URL 编码/解码", "本地 URL 编码互转", R.drawable.art_url_codec, ToolCategory.TEXT) { UrlCodecTool() },
        ToolDef("password", "密码生成器", "长度与字符集自定义、高强度随机", R.drawable.art_password, ToolCategory.TEXT) { PasswordTool() },
        ToolDef("text_count", "文本字数计算器", "字符、中文、行数、单词、字节统计", R.drawable.art_text_count, ToolCategory.TEXT) { TextCountTool() },
        ToolDef("case_convert", "大小写转换", "大写/小写/首字母大写", R.drawable.art_case_convert, ToolCategory.TEXT) { CaseConvertTool() },
        ToolDef("text_dedupe", "文本去重工具", "按行去重、查看重复项", R.drawable.art_text_dedupe, ToolCategory.TEXT) { TextDedupeTool() },
        ToolDef("text_sort", "文本排序工具", "字典序 / 长度排序", R.drawable.art_text_sort, ToolCategory.TEXT) { TextSortTool() },
        ToolDef("find_replace", "文本查找替换", "全部替换并统计次数", R.drawable.art_find_replace, ToolCategory.TEXT) { FindReplaceTool() },
        ToolDef("whitespace", "空白清理工具", "删除多余空格与空行", R.drawable.art_whitespace, ToolCategory.TEXT) { WhitespaceTool() },
        ToolDef("split_merge", "文本分割/合并", "按分隔符拆分、多行合并", R.drawable.art_split_merge, ToolCategory.TEXT) { SplitMergeTool() },
        ToolDef("zh_convert", "简繁转换工具", "简体 ↔ 繁体（本地字库）", R.drawable.art_zh_convert, ToolCategory.TEXT) { ZhConvertTool() },

        // ---------- 影音与图像 ----------
        ToolDef("image_format", "图片格式转换", "jpg / png / bmp / tif / webp 互转", R.drawable.art_image_format, ToolCategory.MEDIA) { ImageFormatConvertTool() },
        ToolDef("image_resize", "修改图片尺寸", "按像素精确缩放图片", R.drawable.art_image_resize, ToolCategory.MEDIA) { ImageResizeTool() },
        ToolDef("id_photo", "证件照尺寸调整", "一寸、二寸、护照等规格自动裁剪", R.drawable.art_id_photo, ToolCategory.MEDIA) { IdPhotoTool() },
        ToolDef("image_compress", "图片压缩", "质量与边长控制，减小文件体积", R.drawable.art_image_compress, ToolCategory.MEDIA) { ImageCompressTool() },
        ToolDef("image_crop", "图片裁剪", "拖动框选、比例锁定、缩放裁剪", R.drawable.art_image_crop, ToolCategory.MEDIA) { ImageCropTool() },
        ToolDef("image_stitch", "图片拼接", "多图竖向 / 横向拼接", R.drawable.art_image_stitch, ToolCategory.MEDIA) { ImageStitchTool() },
        ToolDef("word_to_pdf", "Word 转 PDF", ".docx 文本段落转 PDF（离线）", R.drawable.art_word_to_pdf, ToolCategory.MEDIA) { WordToPdfTool() },
        ToolDef("long_image_to_pdf", "长图转 PDF", "长截图、长海报生成为 PDF", R.drawable.art_long_image_to_pdf, ToolCategory.MEDIA) { LongImageToPdfTool() },
        ToolDef("pdf_to_long_image", "PDF 转长图", "PDF 各页渲染后竖向拼接", R.drawable.art_pdf_to_long_image, ToolCategory.MEDIA) { PdfToLongImageTool() },
        ToolDef("ppt_to_images", "PPT 转图片", ".pptx 每页转成一张 PNG", R.drawable.art_ppt_to_images, ToolCategory.MEDIA) { PptToImagesTool() },
        ToolDef("images_to_ppt", "图片转 PPT", "多张图片按顺序生成 .pptx", R.drawable.art_images_to_ppt, ToolCategory.MEDIA) { ImagesToPptTool() },
        ToolDef("video_to_audio", "视频转音频", "提取视频原声为 M4A", R.drawable.art_video_to_audio, ToolCategory.MEDIA) { VideoToAudioTool() },
        ToolDef("video_to_gif", "视频转 GIF", "抽帧生成动图", R.drawable.art_video_to_gif, ToolCategory.MEDIA) { VideoToGifTool() },
        ToolDef("video_edit", "视频格式转换/变速/压缩", "输出 MP4(H.264)，支持变速与重编码", R.drawable.art_video_edit, ToolCategory.MEDIA) { VideoEditTool() },

        // ---------- 函数绘图 ----------
        ToolDef("graph_2d", "函数绘图器（2D）", "显函数/极坐标/参数方程/隐函数/不等式，滑块与导出", R.drawable.art_graph_2d, ToolCategory.GRAPH) { FunctionGraphTool() },
        ToolDef("graph_3d", "三维函数绘图器", "z=f(x,y) 曲面，旋转查看与导出", R.drawable.art_graph_3d, ToolCategory.GRAPH) { Surface3DTool() },
        ToolDef("research_plot", "科研绘图（在线工具）", "精选免费在线绘图/统计/热图/PCA 网站，一键跳转并导出", R.drawable.art_research_plot, ToolCategory.GRAPH) { ResearchPlotTool() },

        // ---------- 知识查询 ----------
        ToolDef("shortcut_keys", "电脑快捷键查询", "Windows / macOS 常用与进阶快捷键", R.drawable.art_shortcut_keys, ToolCategory.KNOWLEDGE) { ShortcutTool() },
        ToolDef("constants", "科学常量表", "数学、物理、电磁、量子、天文常用常数，可搜索分类", R.drawable.art_constants, ToolCategory.KNOWLEDGE) { ConstantsTool() },
        ToolDef("formula_query", "数学物理公式查询", "按科目分类的数学/物理公式大全（约 1200 条），支持搜索与章节筛选", R.drawable.art_formula_query, ToolCategory.KNOWLEDGE) { FormulaTool() },
        ToolDef("probability", "概率论公式与分布", "概率公式大全 + 正态/二项/泊松等分布计算", R.drawable.art_probability, ToolCategory.KNOWLEDGE) { ProbabilityTool() },
        ToolDef("vocab", "考研背单词", "词库搜索、卡片背诵、自定义词库导入", R.drawable.art_vocab, ToolCategory.KNOWLEDGE) { VocabTool() },

        // ---------- 实用工具 ----------
        ToolDef("qr_code", "二维码生成与识别", "本地图片识别、批量生成、保存与分享", R.drawable.art_qr_code, ToolCategory.EXTRA) { QrCodeTool() },
        ToolDef("bmi", "BMI 计算器", "身体质量指数计算", R.drawable.art_bmi, ToolCategory.EXTRA) { BmiTool() },
        ToolDef("fuel", "油耗计算器", "记录油耗、本地统计", R.drawable.art_fuel, ToolCategory.EXTRA) { FuelConsumptionTool() },
        ToolDef("aa_split", "AA 分摊计算器", "多人消费自动分摊到分", R.drawable.art_aa_split, ToolCategory.EXTRA) { AaSplitTool() },
        ToolDef("lunar", "农历公历互查", "内置 ICU 万年历，离线查询", R.drawable.art_lunar, ToolCategory.EXTRA) { LunarCalendarTool() },
        ToolDef("ganzhi", "生肖天干地支", "生肖、年干支、日干支查询", R.drawable.art_ganzhi, ToolCategory.EXTRA) { GanzhiTool() },
        ToolDef("color_picker", "颜色拾取器", "RGB/HEX/HSV/HSL/CMYK 互转，支持从图片任意点取色并识别颜色名称", R.drawable.art_color_picker, ToolCategory.EXTRA) { ColorPickerTool() },
        ToolDef("notes", "备忘录", "本地新建、编辑、搜索、删除备忘", R.drawable.art_notes, ToolCategory.EXTRA) { NotesTool() },
        ToolDef("flashlight", "手电筒", "一键开关闪光灯，退出自动关闭", R.drawable.art_flashlight, ToolCategory.EXTRA) { FlashlightTool() },
        ToolDef("compass", "指南针", "传感器实时方向，带 2° 刻度、30° 角度数字与指针", R.drawable.art_compass, ToolCategory.EXTRA) { CompassTool() },
        ToolDef("mirror", "镜子", "前置/后置摄像头全屏预览，画面不左右翻转", R.drawable.art_mirror, ToolCategory.EXTRA) { MirrorTool() },
        ToolDef("recorder", "录音机", "本地录音、播放、分享、删除", R.drawable.art_recorder, ToolCategory.EXTRA) { RecorderTool() },
        ToolDef("zip_compress", "压缩文件", "多选文件打包成 ZIP，本地处理", R.drawable.art_zip_compress, ToolCategory.EXTRA) { ZipCompressTool() },
        ToolDef("zip_extract", "解压文件", "ZIP 解压到应用文件夹", R.drawable.art_zip_extract, ToolCategory.EXTRA) { ZipExtractTool() },

        ToolDef("stopwatch", "秒表", "单调时钟、分圈计时与成绩分享", R.drawable.art_stopwatch, ToolCategory.EXTRA) { ClockPanel(false) },
        ToolDef("timer", "专注倒计时", "番茄钟、休息、前台到时提示", R.drawable.art_timer, ToolCategory.EXTRA) { ClockPanel(true) },
        ToolDef("zone", "世界时钟", "跨时区会议排期与夏令时换算", R.drawable.art_zone, ToolCategory.EXTRA) { WorldClock() },
        ToolDef("epoch", "时间戳转换", "秒、毫秒和本地日期互转", R.drawable.art_epoch, ToolCategory.CALC) { EpochTool() },
        ToolDef("birthday", "年龄与生日", "周岁、出生天数和下次生日", R.drawable.art_birthday, ToolCategory.EXTRA) { AgeTool() },
        ToolDef("sale", "折扣与优惠券", "满减、打折顺序与实付金额", R.drawable.art_sale, ToolCategory.EXTRA) { Workbench("sale") },
        ToolDef("price", "比价助手", "两种包装折算到相同单位", R.drawable.art_price, ToolCategory.EXTRA) { Workbench("price") },
        ToolDef("electricity", "用电成本", "家电每月耗电量和电费估算", R.drawable.art_electricity, ToolCategory.EXTRA) { Workbench("electricity") },
        ToolDef("battery", "电池续航", "容量、负载与转换损耗估算", R.drawable.art_battery, ToolCategory.CALC) { Workbench("battery") },
        ToolDef("ohm", "欧姆定律", "已知两项，反算电压电流电阻功率", R.drawable.art_ohm, ToolCategory.CALC) { Workbench("ohm") },
        ToolDef("parallel", "串并联电阻", "多只电阻串联与并联等效阻值", R.drawable.art_parallel, ToolCategory.CALC) { Workbench("parallel") },
        ToolDef("rc", "RC 滤波器", "截止频率、时间常数和充电曲线", R.drawable.art_rc, ToolCategory.CALC) { Workbench("rc") },
        ToolDef("print_size", "照片冲印尺寸", "像素、打印分辨率与纸张尺寸", R.drawable.art_print_size, ToolCategory.MEDIA) { Workbench("print_size") },
        ToolDef("pipeline", "文本流水线", "清洗、去重、排序、加编号与分享", R.drawable.art_pipeline, ToolCategory.TEXT) { TextPipeline() },
        ToolDef("json", "JSON 格式化", "本地美化、压缩和语法检查", R.drawable.art_json, ToolCategory.TEXT) { JsonPanel() },
        ToolDef("uuid", "UUID 生成", "批量生成随机 UUID、移除连字符", R.drawable.art_uuid, ToolCategory.TEXT) { UuidPanel() },
        ToolDef("level", "气泡水平仪", "加速度计、相对校零与锁定", R.drawable.art_level, ToolCategory.EXTRA) { LevelPanel() },
        ToolDef("distance", "经纬度测距", "两地大圆距离与初始方位角", R.drawable.art_distance, ToolCategory.EXTRA) { Workbench("distance") },
        ToolDef("exposure", "摄影曝光换算", "光圈、快门和感光度等效曝光", R.drawable.art_exposure, ToolCategory.MEDIA) { Workbench("exposure") },
        ToolDef("histogram", "数据直方图", "等宽分箱、均值、中位数与分布", R.drawable.art_histogram, ToolCategory.GRAPH) { HistogramPanel() }
    )

    fun byId(id: String): ToolDef? = all.firstOrNull { it.id == id }

    fun byCategory(category: ToolCategory): List<ToolDef> =
        all.filter { it.category == category }
}
