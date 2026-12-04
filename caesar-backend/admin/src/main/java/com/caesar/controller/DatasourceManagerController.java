package com.caesar.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.caesar.entity.CaesarDatasource;
import com.caesar.entity.vo.CaesarDatasourceVo;
import com.caesar.model.JsonResponse;
import com.caesar.service.DatasourceService;
import com.caesar.service.UserManagerService;
import com.caesar.tool.BeanConverterTools;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.logging.Logger;

@RestController
@RequestMapping("/datasource")
public class DatasourceManagerController {

    private static final Logger logger = Logger.getLogger(DatasourceManagerController.class.getName());

    @Autowired
    DatasourceService datasourceService;

    @Autowired
    UserManagerService userManagerService;


    @PostMapping("/addDatasource")
    public JsonResponse<String> addDatasource(@RequestBody CaesarDatasourceVo datasource){
        if (datasource.getDatasourceType() != 1 && datasource.getDatasourceType() != 2) {
            return JsonResponse.fail("数据源类型必须选择测试或生产");
        }
        try {
            CaesarDatasource caesarDatasource = BeanConverterTools.convert(datasource, CaesarDatasource.class);
            caesarDatasource.setOwnerId(userManagerService.getUserIdFromUserName(datasource.getOwnerName()));
            if (datasourceService.addDatasource(caesarDatasource)) {
                return JsonResponse.success("添加数据源信息成功");
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        logger.info("添加数据源信息失败");
        return JsonResponse.fail("添加数据源信息失败");
    }

    @RequestMapping(value = "/deleteDatasource", method = {RequestMethod.GET, RequestMethod.DELETE})
    public JsonResponse<String> deleteDatasource(@RequestParam int id){
        try {
            if (datasourceService.deleteDatasource(id)) {
                return JsonResponse.success("删除数据源信息成功");
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        logger.info("删除数据源信息失败");
        return JsonResponse.fail("删除数据源信息失败");
    }

    @GetMapping("/getDatasourceList")
    public JsonResponse<List<CaesarDatasource>> getDatasourceList(){
        try {
            List<CaesarDatasource> rows = datasourceService.list();
            for (CaesarDatasource row : rows) {
                try {
                    JSONObject info = JSON.parseObject(row.getDatasourceInfo());
                    if (info != null) {
                        info.remove("password");
                        row.setDatasourceInfo(info.toJSONString());
                    } else row.setDatasourceInfo("{}");
                } catch (Exception ignored) { row.setDatasourceInfo("{}"); }
            }
            return JsonResponse.success(rows);
        }catch (Exception e){
            e.printStackTrace();
        }
        logger.info("获取数据源列表信息失败!");
        return JsonResponse.fail("获取数据源列表信息失败!");
    }


    /**
     * 数据源有效性测试，未实现
     *
     * @param datasource
     * @return
     */
    @PostMapping("/test")
    public JsonResponse<Boolean> test(@RequestBody CaesarDatasourceVo datasource){

        return JsonResponse.fail();

    }

}
