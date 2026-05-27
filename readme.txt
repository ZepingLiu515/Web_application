2023.04.22 星期六
	添加了上传文件的上传页面和后台Servlet接收功能，上传页面用两种方式上传文件。
	添加了上传页面，可以用IDEA导入看看，需要D盘建好upload目录。
	Project Structure里引入Tomcat常规库

作业要求：
1.在这个device_file.jsp页面的下半部空白处或者新建一个页面显示上传的所有文件信息，每个设备ID是唯一的，一个设备ID对应好几个文件；
2.存附件进数据库可用public_attachment，其中parent_id=device_id
3.DeviceDao的saveUploadFileRecord留了个写数据库的步骤给大家完成。

2025.06.02 星期一
1.修改了Db.java的链接；升级到对接MySQL 8.0数据库；
2.拷贝了JDBC 8.0.20进来到lib，删除了原来的JDBC 5.0.9；lib下拷进去了：mysql-connector-java-8.0.20.jar
3.修改updateRecord，DeviceDao的和MySQLDao的；加入了try结构块；

2026.05.04 星期一
	改成了适应JDK 17和Tomcat 10.1的后端Java，同时修正了一些错误。
	用IDEA2024打开可以直接设置一下JDK就运行；
