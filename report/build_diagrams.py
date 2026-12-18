# coding: utf-8
from pathlib import Path
from xml.etree.ElementTree import Element,SubElement,ElementTree
out=Path('report')
def diagram(name,title,nodes,edges):
 mx=Element('mxfile'); d=SubElement(mx,'diagram',name=title);model=SubElement(d,'mxGraphModel',page='1',pageWidth='1100',pageHeight='620',background='#FFFCF4');root=SubElement(model,'root');SubElement(root,'mxCell',id='0');SubElement(root,'mxCell',id='1',parent='0')
 for id,label,x,y,w,h in nodes:
  c=SubElement(root,'mxCell',id=id,value=label,vertex='1',parent='1',style='rounded=1;whiteSpace=wrap;html=0;fillColor=#FFF0C4;strokeColor=#CCA358;fontColor=#493D2D;fontFamily=Microsoft YaHei;fontSize=18;arcSize=16;');SubElement(c,'mxGeometry',x=str(x),y=str(y),width=str(w),height=str(h),attrib={'as':'geometry'})
 for i,(a,b,label) in enumerate(edges):
  c=SubElement(root,'mxCell',id='e'+str(i),value=label,edge='1',parent='1',source=a,target=b,style='edgeStyle=orthogonalEdgeStyle;rounded=1;endArrow=block;strokeColor=#9A7B44;fontColor=#59462D;fontSize=14;fontFamily=Microsoft YaHei;labelBackgroundColor=#FFFCF4;');SubElement(c,'mxGeometry',relative='1',attrib={'as':'geometry'})
 ElementTree(mx).write(out/(name+'.drawio'),encoding='utf-8',xml_declaration=True)
diagram('architecture','系统架构与单助手关系',[
 ('u','普通用户 / 管理员',30,170,190,85),('f','浏览器界面\nHTML / CSS / JavaScript',290,170,220,85),('s','Spring Boot 后端\n认证与权限 / 业务服务',590,170,230,85),('db','MySQL\n账号 / 档案 / 照片 / 点赞',590,365,230,80),('fs','本地 uploads\n照片与头像文件',290,365,220,80),('ai','Avi / AIService\n组装提示词与档案上下文',590,20,230,80),('llm','DeepSeek API\n生成回答与欢迎语',890,20,190,80),('map','高德地图 API\n底图 / 校园 / 地点查询',890,170,190,85)], [('u','f','操作与反馈'),('f','s','同源 HTTP / JSON'),('s','db','持久化'),('s','fs','上传与清理'),('s','ai','问答请求'),('ai','llm','模型调用'),('s','map','服务端代理 / 查询')])
diagram('interaction','人与 Avi 的交互流程',[
 ('u','用户\n输入猫咪相关问题',25,110,180,85),('f','Avi 浮动聊天面板\n提交问题 / 等待反馈',270,110,210,85),('s','后端认证与输入检查\nAIController',550,110,210,85),('db','读取 cats 最新档案\n名字 / 位置 / 经纬度',550,285,210,85),('llm','DeepSeek\n结合提示词生成答案',840,285,210,85),('reply','返回回答\n面板显示 / 错误提示',270,460,210,85),('admin','管理员维护猫咪档案\n后续问答读取更新数据',25,285,210,85)], [('u','f','1 输入'),('f','s','2 请求'),('s','db','3 读取'),('db','llm','4 注入上下文后调用'),('llm','reply','5 解析回复'),('reply','u','6 阅读'),('admin','db','保存到数据库')])
print('Editable diagrams created.')
