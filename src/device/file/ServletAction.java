package device.file;
/*
 * 待完成：用MVC模式分开DB和Action操作
 * 增删改查看导印统功能的实现
 */
import device.dao.Data;
import device.dao.DeviceDao;
import device.dao.MySQLDao;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.*;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

// 新版本（Tomcat 10.1 用 servlet6 版本）
import org.apache.commons.fileupload2.core.DiskFileItemFactory;
import org.apache.commons.fileupload2.core.FileItem;
import org.apache.commons.fileupload2.core.FileItemFactory;
import org.apache.commons.fileupload2.jakarta.servlet6.JakartaServletFileUpload;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class ServletAction extends HttpServlet {
	String module="device";
	String sub="file";
	Data data=null;
	String rootPath = "C:\\upload";
	String rootUrl = "/upload";
	public void showDebug(String msg){
		System.out.println("["+(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")).format(new Date())+"]["+module+"/"+sub+"/ServletAction]"+msg);
	}
	/*
	 * 处理顺序：先是service，后根据情况doGet或者doPost
	 */
	public void service(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
		try {
			processAction(request,response);
		} catch (JSONException e) {
			e.printStackTrace();
		}
	}
	/*========================================函数分流 开始========================================*/
	public void processAction(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException, JSONException {
		HttpSession session = request.getSession();
		request.setCharacterEncoding("UTF-8");
		//设置以下头信息允许跨域
		response.setHeader("Access-Control-Allow-Origin", "*");
		response.setHeader("Access-Control-Allow-Methods", "*");
		response.setHeader("Access-Control-Max-Age", "3600");
		response.setHeader("Access-Control-Allow-Headers", "*");
		response.setHeader("Access-Control-Allow-Credentials", "true");
		data=getPageParameters(request,response);
		String action = data.getParam().getString("action");
		boolean actionOk = false;
		int resultCode=0;
		String resultMsg="ok";
		JSONObject json=new JSONObject(); 
		showDebug("[processAction]收到的action是："+action);
		if (action == null){
			resultMsg="传递过来的action是NULL";
		}else{
			json.put("action",action);
			json.put("result_code",0);
			json.put("result_msg","ok");
			//这几个常规增删改查功能
			if (action.equals("get_device_record")) {
				actionOk=true;
				try {
					getDeviceRecord(request, response, json);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
			if (action.equals("add_device_record")) {
				actionOk=true;
				try {
					addDeviceRecord(request, response, json);
				} catch (JSONException e) {
					e.printStackTrace();
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
			if (action.equals("modify_device_record")) {
				actionOk=true;
				try {
					modifyDeviceRecord(request, response, json);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
			if (action.equals("delete_device_record")) {
				actionOk=true;
				try {
					deleteDeviceRecord(request, response, json);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}

			if (action.equals("query_record")) {
				actionOk=true;
				try {
					queryRecord(request, response, json);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
			if (action.equals("update_record")) {
				actionOk=true;
				try {
					updateRecord(request, response, json);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
			if(action.equals("upload_file")){
				actionOk=true;
				try {
					uploadFile(request, response, json);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
			try {
				responseBack(request,response,data,json);
			} catch (JSONException e) {
				e.printStackTrace();
			}
		}
	}
	/*========================================函数分流 结束========================================*/
	/*========================================公共函数 开始========================================*/
	private Data getPageParameters(HttpServletRequest request,HttpServletResponse response) throws JSONException{
		Data data=new Data();
		HttpSession session = request.getSession();
		/*----------------------------------------获取所有表单信息 开始----------------------------------------*/
		showDebug("[getPageParameters]----------------------------------------获取所有表单信息 开始----------------------------------------");
		JSONObject param=data.getParam();
		Enumeration requestNames=request.getParameterNames();
		for(Enumeration e=requestNames;e.hasMoreElements();){
			String thisName=e.nextElement().toString();
			String thisValue=request.getParameter(thisName);
			showDebug("[getPageParameters]"+thisName+"="+thisValue);
			param.put(thisName, thisValue);
		}
		showDebug("[getPageParameters]data的Param="+data.getParam().toString());
		showDebug("[getPageParameters]----------------------------------------获取所有表单信息 完毕----------------------------------------");
		/*----------------------------------------获取所有表单信息 完毕----------------------------------------*/
		return data;
	}
	private void responseBack(HttpServletRequest request,HttpServletResponse response,Data data,JSONObject json) throws JSONException {
		/*----------------------------------------获取所有服务器端信息 开始----------------------------------------*/
		boolean isAjax=true;if (request.getHeader("x-requested-with") == null || request.getHeader("x-requested-with").equals("com.tencent.mm")){isAjax=false;}	//判断是异步请求还是同步请求，腾讯的特殊
		//如果有参数就另外处理
		if(data.getParam().has("ajax") && data.getParam().getString("ajax").equals("true")){isAjax=true;};
		json.put("ajax",isAjax);
		/*----------------------------------------获取所有服务器端信息 结束----------------------------------------*/
		if(json.has("ajax") && json.getBoolean("ajax")){
			showDebug("[responseBack]ajax方式返回数据，页面局部刷新");
			response.setContentType("application/json; charset=UTF-8");
			try {
				response.getWriter().print(json);
				response.getWriter().flush();
				response.getWriter().close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}else{
			showDebug("[responseBack]跳转方式返回数据，页面跳转到指定页面");
			String action=json.getString("action");
			String errorNo="0";
			String errorMsg="ok";
			String url = module+"/"+sub+"/result.jsp?action="+action+"&result_code="+errorNo+ "&result_msg=" + errorMsg;
			if(json.has("redirect_url")) url=json.getString("redirect_url");
			try {
				response.sendRedirect(url);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
	/*========================================公共函数 结束========================================*/
	/*========================================MySQL HTTP操作通用函数 开始========================================*/
	private void updateRecord(HttpServletRequest request, HttpServletResponse response,JSONObject json) throws JSONException, SQLException {
		MySQLDao dao=new MySQLDao();
		dao.updateRecord(data,json);
	}
	private void queryRecord(HttpServletRequest request, HttpServletResponse response,JSONObject json) throws JSONException, SQLException {
		MySQLDao dao=new MySQLDao();
		dao.queryRecord(data,json);
	}
	/*========================================MySQL HTTP操作通用函数 结束========================================*/
	/*========================================CRUD业务函数 开始========================================*/
	private void getDeviceRecord(HttpServletRequest request, HttpServletResponse response,JSONObject json) throws JSONException, SQLException {
		DeviceDao dao=new DeviceDao();
		dao.getDeviceRecord(data,json);
	}
	private void modifyDeviceRecord(HttpServletRequest request, HttpServletResponse response,JSONObject json) throws JSONException, SQLException {
		DeviceDao dao=new DeviceDao();
		dao.modifyDeviceRecord(data,json);
	}
	private void deleteDeviceRecord(HttpServletRequest request, HttpServletResponse response,JSONObject json) throws JSONException, SQLException {
		DeviceDao dao=new DeviceDao();
		dao.deleteDeviceRecord(data,json);
	}
	private void addDeviceRecord(HttpServletRequest request, HttpServletResponse response,JSONObject json) throws JSONException, SQLException {
		DeviceDao dao=new DeviceDao();
		dao.addDeviceRecord(data,json);
	}
	/*========================================CRUD业务函数 结束========================================*/
	/*========================================上传文件函数 开始========================================*/
	private void uploadFile(HttpServletRequest request, HttpServletResponse response,JSONObject json) throws JSONException, SQLException {
		uploadFileAttachment(request, response, json);				//上传文件到指定目录，返回文件存放目录和构造出来的url，放在json里传递出来
		saveFileAttachmentRecord(data,json);						//把文件上传后，存在json传递的文件存放信息，保存进数据库表里
	}
	private void uploadFileAttachment(HttpServletRequest request, HttpServletResponse response, JSONObject json) throws JSONException, SQLException {
		// ========== 1. 先做初始化工作，定义一堆目录变量（保留原逻辑）==========
		String fileUrl = null;
		String filePath = rootPath + "\\teach\\" + (new SimpleDateFormat("yyyyMMddHH")).format(new Date());
		String filePathUrl = rootUrl + "/teach/" + (new SimpleDateFormat("yyyyMMddHH")).format(new Date());
		String tmpPath = rootPath + "\\temp\\"; // 临时路径

		showDebug("[uploadFileAttachment]服务器保存根目录：" + rootPath);
		showDebug("[uploadFileAttachment]服务器保存目录：" + filePath + "，临时目录：" + tmpPath);
		showDebug("[uploadFileAttachment]服务器保存后的URL根路径：" + rootUrl);

		// ========== 2. 检查目录是否存在，不存在就创建目录 ==========
		File fileRepository = new File(filePath);
		if (!fileRepository.exists() && !fileRepository.isDirectory()) {
			fileRepository.mkdirs();
		}
		File tmpRepository = new File(tmpPath);
		if (!tmpRepository.exists() && !tmpRepository.isDirectory()) {
			tmpRepository.mkdirs();
		}

		// ========== 3. 定义两个传递结果出来的数组 ==========
		List<Map<String, Object>> fileList = new ArrayList<>();  // 保存收到的文件信息
		List<String> fieldList = new ArrayList<>();              // 保存传递过来的字段信息（简化版）
		// 如果你想保持原来的HashMap格式，用这个：
		// List<Map<String, String>> fieldList = new ArrayList<>();

		// ========== 4. 开始接收上传文件 ==========
		try {
			// 判断是否是 multipart 内容（新API）
			if (JakartaServletFileUpload.isMultipartContent(request)) {
				// 创建 DiskFileItemFactory（设置临时目录，保留原逻辑）
				DiskFileItemFactory dff = DiskFileItemFactory.builder()
						.setPath(tmpRepository.toPath())  // 设置临时目录（新API写法）
						.get();

				// 创建上传处理器
				JakartaServletFileUpload sfu = new JakartaServletFileUpload(dff);
				sfu.setMaxSize(1000000000);  // 指定单个上传文件的最大尺寸

				// 解析请求
				List<FileItem> list = sfu.parseRequest(request);

				for (Iterator<FileItem> iter = list.iterator(); iter.hasNext();) {
					FileItem item = iter.next();

					if (item.isFormField()) {
						// ========== 处理普通表单字段 ==========
						String fieldName = item.getFieldName();
						String fieldValue = item.getString(StandardCharsets.UTF_8);

						data.getParam().put(fieldName, fieldValue);
						// 方式1：简化版存储（推荐）
						fieldList.add(fieldName + "=" + fieldValue);
						json.put(fieldName, fieldValue);
						showDebug("[uploadFileAttachment]收到字段：" + fieldName + "=" + fieldValue);

						// 方式2：如果想保持原来的HashMap格式（二选一，注释掉上面的方式1）
                    /*
                    Map<String, String> map = new HashMap<>();
                    map.put(fieldName, fieldValue);
                    fieldList.add(map);
                    */

					} else {
						// ========== 处理文件字段 ==========
						String fileName = item.getName();
						int fileSize = 0;
						String objectId = null;
						String filePathName = null;

						showDebug("[uploadFileAttachment]收到文件：" + fileName);

						if (fileName != null && !fileName.isEmpty() && item.getSize() > 0) {
							// 处理文件名编码（新API中可能已经是正确的，但为了保险还是处理一下）
							fileName = new String(fileName.getBytes("ISO-8859-1"), "UTF-8");
							// 去掉路径，只取文件名（兼容Windows和Linux）
							if (fileName.lastIndexOf("\\") >= 0) {
								fileName = fileName.substring(fileName.lastIndexOf("\\") + 1);
							}
							if (fileName.lastIndexOf("/") >= 0) {
								fileName = fileName.substring(fileName.lastIndexOf("/") + 1);
							}

							// 生成一个流水号附件id给前端（保留原逻辑）
							objectId = "UPLOAD_" + (new SimpleDateFormat("yyyyMMddHHmmssSSS")).format(new Date());

							// 构造完整保存路径
							filePathName = filePath + "\\" + fileName;
							String safeFileName = System.currentTimeMillis() + "_" + UUID.randomUUID().toString() +
									(fileName.lastIndexOf(".") > 0 ? fileName.substring(fileName.lastIndexOf(".")) : "");
							fileUrl = filePathUrl + "/" + safeFileName;

							showDebug("[uploadFileAttachment]准备保存：fileName=" + fileName + ", filePath=" + filePath + ", fileUrl=" + fileUrl);

							// ========== 保存文件（使用传统IO，更可控）==========
							File uploadedFile = new File(filePath, safeFileName);
							try (InputStream in = item.getInputStream();
								 FileOutputStream out = new FileOutputStream(uploadedFile)) {
								byte[] buffer = new byte[1024];
								int len;
								while ((len = in.read(buffer)) > 0) {
									out.write(buffer, 0, len);
									fileSize += len;
								}
							}

							showDebug("[uploadFileAttachment]文件保存成功，大小：" + fileSize + " 字节");

							// 构造返回结果的json（保持原来的格式）
							Map<String, Object> map = new HashMap<>();
							map.put("file_size", fileSize);
							map.put("file_path_name", filePathName);
							map.put("file_url_name", fileUrl);
							map.put("file_object_id", objectId);
							map.put("original_name", fileName);  // 额外加上原始文件名，方便前端显示
							fileList.add(map);

							showDebug("[uploadFileAttachment]存到：fileName=" + fileName + ", filePath=" + filePath + ", fileSize=" + fileSize + ", fileUrl=" + fileUrl);

						} else {
							showDebug("[uploadFileAttachment]跳过空文件：" + fileName);
						}
					}
				}
			} else {
				showDebug("[uploadFileAttachment]警告：请求不是multipart类型，请检查表单enctype");
			}
		} catch (Exception e) {
			e.printStackTrace();
			json.put("upload_error", e.getMessage());
			showDebug("[uploadFileAttachment]上传异常：" + e.getMessage());
		}

		// ========== 5. 返回结果 ==========
		json.put("upload_files", fileList);
		json.put("upload_fields", fieldList);
		json.put("file_count", fileList.size());
	}
	/*
	功能：把上传文件uploadFileAttachment后，得到的文件信息，保存进数据库表里
	 */
	private void saveFileAttachmentRecord(Data data,JSONObject json) throws JSONException, SQLException {
		//这部分需要自己写
		showDebug("[saveFileRecord]收完文件后，传递出来的json是："+json.toString());
		DeviceDao dao=new DeviceDao();
		dao.saveUploadFileRecord(json,data);
	}
	/*========================================上传文件函数 结束========================================*/
}
