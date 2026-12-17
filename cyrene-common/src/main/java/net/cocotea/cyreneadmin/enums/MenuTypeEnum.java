package net.cocotea.cyreneadmin.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 按钮类型;0目录 1菜单 2按钮（显示标签见字典 menu_type）
 *
 * @author CoCoTea
 * @version 2.0.0
 */
@Getter
@AllArgsConstructor
public enum MenuTypeEnum {
    /**
     * 目录
     */
    DIRECTORY(0, "目录"),
    /**
     * 菜单
     */
    MENU(1, "菜单"),
    /**
     * 按钮
     */
    BUTTON(2, "按钮");

    final Integer code;
    final String name;
}
