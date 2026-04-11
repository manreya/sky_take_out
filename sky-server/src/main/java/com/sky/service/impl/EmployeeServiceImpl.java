package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.context.BaseContext;
import com.sky.dto.EmployeeDTO;
import com.sky.dto.EmployeeLoginDTO;
import com.sky.entity.Employee;
import com.sky.exception.AccountLockedException;
import com.sky.exception.AccountNotFoundException;
import com.sky.exception.BaseException;
import com.sky.exception.PasswordErrorException;
import com.sky.mapper.EmployeeMapper;
import com.sky.result.PageResult;
import com.sky.service.EmployeeService;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.time.LocalDateTime;

@Service

public class EmployeeServiceImpl implements EmployeeService {

    private static final Logger log = LoggerFactory.getLogger(EmployeeServiceImpl.class);
    @Autowired
    private EmployeeMapper employeeMapper;

    /**
     * 员工登录
     *
     * @param employeeLoginDTO
     * @return
     */
    public Employee login(EmployeeLoginDTO employeeLoginDTO) {
        String username = employeeLoginDTO.getUsername();
        String password = employeeLoginDTO.getPassword();
        //加秘
       String password1 = DigestUtils.md5DigestAsHex(password.getBytes());


        //1、根据用户名查询数据库中的数据
        Employee employee = employeeMapper.getByUsername(username);

        //2、处理各种异常情况（用户名不存在、密码不对、账号被锁定）
        if (employee == null) {
            //账号不存在
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }

        //密码比对
        if (!password1.equals(employee.getPassword())) {
            //密码错误
            throw new PasswordErrorException(MessageConstant.PASSWORD_ERROR);
        }

        if (employee.getStatus() == StatusConstant.DISABLE) {
            //账号被锁定
            throw new AccountLockedException(MessageConstant.ACCOUNT_LOCKED);
        }

        //3、返回实体对象
        return employee;
    }

    @Override
    public void addEmployee(EmployeeDTO employeeDTO) {
        Employee employee = new Employee();
        //将DTO对象属性值复制到实体对象中
        BeanUtils.copyProperties(employeeDTO, employee);
        employee.setStatus(StatusConstant.ENABLE);
        employee.setUpdateTime(LocalDateTime.now());
        employee.setCreateTime(LocalDateTime.now());
        employee.setPassword(DigestUtils.md5DigestAsHex("123456".getBytes()));
        // 加入创建人ID
        //从ThreadLocal取得当前登录用户的id
        Long id = BaseContext.getCurrentId();
        employee.setCreateUser(id);
        //对身份证号进行检验
        if (!isValidIdNumber(employeeDTO.getIdNumber())) {
            throw new BaseException(MessageConstant.ID_NUMBER_ERROR);
        }
        //对手机号进行检验
        if (!isValidPhoneNumber(employeeDTO.getPhone())) {
            throw new BaseException(MessageConstant.PHONE_ERROR);
        }


        employeeMapper.add(employee);
    }

    @Override
    public PageResult pageQuery(Integer page, Integer pageSize, String name) {
        //1，设置查询的起始索引和每页记录数
        PageHelper.startPage(page, pageSize);
        //2，执行查询
        Page<Employee> p = employeeMapper.pageQuery(name);

        return new PageResult( p.getTotal(), p.getResult());
    }

    @Override
    public void updateStatus(Integer status, Long id) {
        employeeMapper.updateStatus(status, id);
    }

    @Override
    public void update(EmployeeDTO employeeDTO) {
        Employee employee = new Employee();
        //将DTO对象属性值复制到实体对象中
        BeanUtils.copyProperties(employeeDTO, employee);
        employee.setUpdateTime(LocalDateTime.now());
        employee.setUpdateUser(BaseContext.getCurrentId());
        //对身份证号进行检验
        if (!isValidIdNumber(employeeDTO.getIdNumber())) {
            throw new BaseException(MessageConstant.ID_NUMBER_ERROR);
        }
        //对手机号进行检验
        if (!isValidPhoneNumber(employeeDTO.getPhone())) {
            throw new BaseException(MessageConstant.PHONE_ERROR);
        }

        employeeMapper.update(employee);
    }

    @Override
    public Employee getById(Long id) {
        return employeeMapper.getById(id);
    }

    /**
     * 验证身份证号格式是否正确
     * @param idNumber 身份证号
     * @return true-格式正确, false-格式错误
     */
    private boolean isValidIdNumber(String idNumber) {
        // 1. 基本非空校验
        if (idNumber == null || idNumber.isEmpty()) {
            return false;
        }

        // 2. 长度校验(15位或18位)
        if (idNumber.length() != 15 && idNumber.length() != 18) {
            return false;
        }

        // 3. 正则表达式校验
        // 18位身份证: 前17位为数字,最后一位为数字或X/x
        // 15位身份证: 全部为数字
        String regex = "(^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$)|" +
                "(^[1-9]\\d{5}\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}$)";

        if (!idNumber.matches(regex)) {
            return false;
        }

        // 4. 18位身份证需要验证校验码
        if (idNumber.length() == 18) {
            return validateIdCard18(idNumber);
        }

        return true;
    }

    /**
     * 验证18位身份证号的校验码
     * @param idCard 18位身份证号
     * @return true-校验通过, false-校验失败
     */
    private boolean validateIdCard18(String idCard) {
        // 加权因子
        int[] weightFactor = {7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2};
        // 校验码对应值
        char[] checkCode = {'1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2'};

        int sum = 0;
        for (int i = 0; i < 17; i++) {
            sum += (idCard.charAt(i) - '0') * weightFactor[i];
        }

        // 计算校验码
        char code = checkCode[sum % 11];
        // 比较校验码(不区分大小写)
        return Character.toUpperCase(idCard.charAt(17)) == code;
    }
    /**
     * 验证手机号格式是否正确
     * @param phoneNumber 手机号
     * @return true-格式正确, false-格式错误
     */
    private boolean isValidPhoneNumber(String phoneNumber) {
        // 1. 非空校验
        if (phoneNumber == null || phoneNumber.isEmpty()) {
            return false;
        }

        // 2. 长度校验
        if (phoneNumber.length() != 11) {
            return false;
        }

        // 3. 正则表达式校验
        // 目前支持的号段:
        // 移动: 134-139, 147, 150-152, 157-159, 178, 182-184, 187-188, 198
        // 联通: 130-132, 145, 155-156, 166, 175-176, 185-186
        // 电信: 133, 149, 153, 173, 177, 180-181, 189, 199
        // 虚拟运营商: 170
        String regex = "^1(3[0-9]|4[57]|5[0-35-9]|6[6]|7[035-8]|8[0-9]|9[89])\\d{8}$";

        return phoneNumber.matches(regex);
    }

}
