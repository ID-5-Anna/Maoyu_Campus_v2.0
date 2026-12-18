# coding: utf-8
from pathlib import Path
from PIL import Image,ImageDraw
from docx import Document
from docx.shared import Cm,Pt,RGBColor
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.enum.text import WD_ALIGN_PARAGRAPH
out=Path('report');doc=Document();sec=doc.sections[0];sec.page_width=Cm(21);sec.page_height=Cm(29.7);sec.top_margin=Cm(1.8);sec.bottom_margin=Cm(1.7);sec.left_margin=Cm(2);sec.right_margin=Cm(2)
for name in ['Normal','Title','Heading 1','Heading 2']:
 st=doc.styles[name];st.font.name='Microsoft YaHei';st.element.rPr.rFonts.set(qn('w:eastAsia'),'微软雅黑');st.font.color.rgb=RGBColor.from_string('493D2D')
doc.styles['Normal'].font.size=Pt(10.5);doc.styles['Normal'].paragraph_format.line_spacing=1.18;doc.styles['Normal'].paragraph_format.space_after=Pt(7)
for name,size in [('Title',27),('Heading 1',18),('Heading 2',12)]:
 doc.styles[name].font.size=Pt(size);doc.styles[name].paragraph_format.space_before=Pt(9);doc.styles[name].paragraph_format.space_after=Pt(8)
# Small original cat logo, repeated in document header.
im=Image.new('RGBA',(180,150),(0,0,0,0));d=ImageDraw.Draw(im);d.polygon([(35,68),(32,16),(73,45),(113,45),(150,16),(146,75)],fill='#E4BB68',outline='#806035');d.ellipse((28,38,152,139),fill='#E4BB68',outline='#806035',width=3);d.ellipse((63,80,71,90),fill='#493D2D');d.ellipse((112,80,120,90),fill='#493D2D');d.polygon([(84,99),(100,99),(92,108)],fill='#A96F60');d.line((92,107,92,118),fill='#806035',width=2);im.save(out/'cat-logo.png')
h=sec.header.paragraphs[0];h.add_run().add_picture(str(out/'cat-logo.png'),width=Cm(.8));h.add_run('  猫屿学院  MAOYU CAMPUS').font.size=Pt(9)
f=sec.footer.paragraphs[0];f.alignment=WD_ALIGN_PARAGRAPH.RIGHT;f.add_run('校园猫咪观察站  /  ');field=OxmlElement('w:fldSimple');field.set(qn('w:instr'),'PAGE');f._p.append(field)
def shade(cell,color):
 pr=cell._tc.get_or_add_tcPr();x=OxmlElement('w:shd');x.set(qn('w:fill'),color);pr.append(x)
def title(n,text):doc.add_paragraph(f'{n:02d}  {text}','Heading 1')
def para(text):doc.add_paragraph(text)
def sub(t,text):doc.add_paragraph(t,'Heading 2');para(text)
def table(headers,rows,widths=None):
 t=doc.add_table(rows=1,cols=len(headers));t.autofit=False
 for i,h in enumerate(headers):t.rows[0].cells[i].text=h;shade(t.rows[0].cells[i],'F2D58D')
 for j,row in enumerate(rows):
  cells=t.add_row().cells
  for i,v in enumerate(row):cells[i].text=v;shade(cells[i],'FFFAED' if j%2==0 else 'FFFFFF')
 for row in t.rows:
  for i,c in enumerate(row.cells):
   if widths:c.width=Cm(widths[i])
   for p in c.paragraphs:
    p.paragraph_format.space_after=Pt(5);p.paragraph_format.space_before=Pt(5)
    for run in p.runs:run.font.size=Pt(9)
  trpr=row._tr.get_or_add_trPr();trpr.append(OxmlElement('w:cantSplit'))
 return t
def page():doc.add_page_break()
def fig(name,caption):
 doc.add_picture(str(out/name),width=Cm(17));p=doc.add_paragraph(caption);p.alignment=WD_ALIGN_PARAGRAPH.CENTER
 for run in p.runs:run.font.size=Pt(9)
# 1
p=doc.add_paragraph('大模型应用开发实验报告','Title');doc.add_paragraph('猫屿学院：校园猫咪观察与 AI 陪伴系统','Subtitle')
para('项目：Maoyu Campus     代码分支：Maoyu-campus\n核对日期：2026年12月18日')
title(1,'实验目标与主要功能')
para('在原 Java 课程项目基础上，完成前后端数据连接、用户权限与大模型能力整合，形成面向华东师范大学中北校区的校园猫咪观察平台。系统围绕“认识猫咪、找到出没地点、分享照片、向 Avi 提问”组织功能。')
table(['模块','已实现功能'],[
('注册与登录','普通用户注册后登录；会话保持与退出；Anna 为预设管理员，后端按角色限制写入。'),
('个人资料与欢迎','修改头像、生日和签名；记录加入日期与登录天数；登录后显示相识天数和 Avi 欢迎卡片，模型不可用时使用本地问候语。'),
('猫咪档案','读取名字、位置、介绍、毛色、图片地址和点赞数；分类筛选与首页推荐；管理员新增、编辑、删除，数量随数据变化。'),
('校园地图','高德在线底图定位中北校区；展示有效猫咪坐标及田家炳教育书院、16宿舍、夏雨岛；猫爪按钮返回校园。'),
('照片墙','上传、预览和浏览照片；保存描述与上传者；心形点赞及粒子效果；管理员确认后删除照片记录与对应上传文件。'),
('每日点赞','每位登录用户对同一只猫咪、同一张照片每天各限一次；按北京时间自然日计算，重复请求不累计。'),
('Avi 助手','浮动小猫可拖动、唤醒和展开聊天；回答猫咪相关问题，读取数据库档案及位置坐标；支持登录欢迎语生成。')],[3.2,13.8])
# 2
page();title(2,'系统架构与数据设计')
para('前端使用原生 HTML、CSS 和 JavaScript；后端使用 Java 17、Spring Boot 4.0.1、Spring Security 与 Spring Data JPA，点赞事务采用 JdbcTemplate。MySQL 8.0 保存结构化数据，上传目录保存图片文件。')
fig('architecture.png','图1  系统架构与单 AI 助手的依赖关系')
table(['数据表 / 位置','核心字段与用途'],[
('app_users','账号、密码哈希、角色、头像、签名、生日、加入日期、登录天数、最近欢迎语。'),
('cats','猫咪名字、毛色、介绍、图片地址、位置名、经纬度、亲人标记、点赞数及时间戳。'),
('cat_photos','照片地址、猫咪关联 ID、描述、上传者、点赞数、上传时间。'),
('daily_likes','用户名、目标类型、目标 ID、日期；四字段联合唯一约束防止重复点赞。'),
('uploads/','照片与头像文件；数据库保存 URL。页面展示图片时通过静态资源映射访问。')],[3.5,13.5])
para('地图与 Avi 共用 cats 数据源，因此管理员更新档案后，后续查询和问答可以读取最新资料。当前档案编辑接口未提供经纬度字段；已有坐标可由数据库维护，界面坐标编辑可作为后续扩展。')
# 3
page();title(3,'Avi 的人机交互与模型设计')
para('项目采用“单 AI 助手 + 业务服务”的结构。Avi 是统一交互入口；AIService 负责组织模型请求，地图服务、档案服务和欢迎服务负责确定性业务逻辑。它们没有独立目标与相互协商流程，因此不属于多智能体系统。')
fig('interaction.png','图2  用户、Avi、档案数据库与大模型的交互流程')
sub('问答链路','用户输入问题 → 前端提交 /api/ai/chat → 校验登录与输入 → 查询猫咪档案 → 将名字、位置、GCJ-02 经纬度、介绍和点赞数注入系统提示词 → 调用配置的模型 → 解析回复 → 显示答案或错误提示。')
sub('模型与上下文','本地配置使用 DeepSeek 接口及 deepseek-flash 模型标识，URL、模型名和 API Key 可外置调整。采用数据库全量档案注入提示词的方式，没有向量检索库，也没有工具自主调用。每次问答使用当前问题，尚未实现多轮记忆和流式输出。')
sub('回答约束与欢迎语','提示词限定校园猫咪话题，要求不编造缺失位置、不将档案坐标描述为实时定位。欢迎语结合相识天数、风格提示及近期问候去重生成；失败时回退本地短句。')
#4
page();title(4,'页面设计与关键实现')
para('视觉以温馨暖黄色为主，采用 UI UX Pro Max 的配色、层级、可访问性与动效指导，并结合项目自己的水彩素材形成“校园手账”风格。')
# illustration strip from provided assets, design element rather than fabricated screenshot.
assets=sorted(Path('pics/cats').glob('*.jpg'))
strip=Image.new('RGB',(1500,270),'#FFF8E6')
from PIL import ImageOps
for i,p in enumerate(assets[:5]):
 photo=ImageOps.fit(ImageOps.exif_transpose(Image.open(p)).convert('RGB'),(280,250));strip.paste(photo,(i*300+10,10))
strip.save(out/'photo-strip.jpg');doc.add_picture(str(out/'photo-strip.jpg'),width=Cm(17))
doc.add_paragraph('真实猫咪照片用于滚动展示；此处为项目素材展示，不作为运行截图。').runs[0].font.size=Pt(8)
sub('背景、排版与导航','9 张水彩背景按数字文件名顺序播放，使用 cover 裁剪铺满视口；背景顶部随导航栏高度对齐，不透明度约48%，叠加轻薄暖黄遮罩。首页四张卡片分别进入档案、地图、Avi 问答和照片墙；滚动照片带展示5张真实猫咪照片。')
sub('可读性与交互反馈','页面标题使用白色圆角底；导航以 SVG 图标替代简单表情。地图采用奶油色边框、水彩小猫装饰和猫爪拉线按钮。编辑弹窗支持取消、关闭按钮、Esc 与遮罩关闭；布局适配手机，减少动态效果设置下停止轮播和粒子动画。')
sub('点赞与文件一致性','点赞时仅更新当前按钮数字，不重新加载照片墙，避免清空 DOM 和图片重载导致闪动。后端在事务中锁定目标、写入每日记录并增加总数；重复点赞返回409。删除照片先提交数据库，再清理本地上传文件，回滚时保留图片。')
sub('权限与配置','密码以 BCrypt 哈希保存，登录使用 HttpOnly 会话 Cookie，写入请求携带 CSRF token。普通用户可浏览、点赞和上传，管理员可管理猫咪并删除照片。数据库密码、模型 Key 和地图 Key 由 .env 加载并被 Git 忽略；高德安全密钥和 Web服务 Key 留在服务端。')
#5
page();title(5,'实验验证、结果与改进')
para('在本机 JDK 17 与 MySQL 环境下重新运行 Maven 完整测试：17 项执行，0 失败，0 错误。结果来自 target/report-validation.log；自动测试覆盖范围如下。')
table(['测试类别','数量','验证内容'],[
('认证与权限','6','匿名访问受限；注册及会话；普通用户不能修改档案、删除照片；管理员操作与 CSRF。'),
('地图服务','4','公开配置不暴露私密 Key；校园地址解析及缓存；代理路径限制；16宿舍别名与校区范围。'),
('猫咪持久化','2','保存、重新读取、编辑后保留点赞数；非法字段及不存在目标的处理。'),
('每日点赞','1','首次点赞成功，再次请求返回409。跨自然日和多用户并发建议补充端到端测试。'),
('照片文件清理','3','提交后删除；回滚时保留文件；非法路径与缺失文件处理。'),
('启动上下文','1','应用上下文及依赖配置可初始化。')],[3.1,1.1,12.8])
sub('交互验证与显示口径','此前已在浏览器验证管理员登录、普通账号注册登录、弹窗取消/关闭，以及三个校园地点标记。最新视觉细节主要完成代码与语法检查，仍需在目标浏览器验收；不能将自动测试通过等同于全部页面视觉通过。地图文字“已标注3处喵出没地点；5只猫咪的实时位置待完善”为展示文案，不代表传感器实时定位。')
sub('实验结果','项目已从静态页面展示升级为具有持久化数据、分级权限、地图和大模型问答的完整 Web 应用。Avi 使用与地图一致的猫咪档案，用户的浏览、分享与管理员维护形成数据闭环。')
sub('当前限制与后续方向','当前无多智能体协作、实时追踪、多轮对话及向量知识检索；地图坐标维护、图片校验与生产级部署仍可完善。下一步可添加管理员地图选点、带来源的知识库回答，以及多轮会话，优先解决数据准确性与可解释性。')
sub('复现与资料','在项目根目录配置 .env，确认 MySQL 可用后运行 .\\mvnw.cmd spring-boot:run，访问 http://localhost:8080。普通用户自行注册，管理员账号为 Anna；报告不附密码或真实 Key。\n代码：https://github.com/ID-5-Anna/Maoyu_Campus/tree/Maoyu-campus\n实现依据：项目 Controller、Service、Entity、静态前端及测试源码。')
doc.save(out/'猫屿学院实验报告.docx');print('Report DOCX created.')
