/*
 *  Copyright (C) 2017 Dirk Lemmermann Software & Consulting (dlsc.com)
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *          http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package com.calendarfx.app.view;

import com.calendarfx.view.Messages;
import com.calendarfx.view.print.ViewType;
import impl.com.calendarfx.app.view.StatisticsPageSkin;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.Skin;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import org.kordamp.ikonli.fontawesome.FontAwesome;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.format.DateTimeFormatter;

public class StatisticsPage extends com.calendarfx.view.page.PageBase {

    public enum StatisticsMode {
        MONTHLY,
        YEARLY
    }

    private final ToggleButton displayModeButton;

    public StatisticsPage() {
        getStyleClass().add("statistics-page");
        setDateTimeFormatter(DateTimeFormatter.ofPattern(Messages.getString("YearPage.DATE_FORMAT")));

        displayModeButton = new ToggleButton();
        displayModeButton.setMaxHeight(Double.MAX_VALUE);
        displayModeButton.setId("display-mode-button");
        displayModeButton.setTooltip(new Tooltip("Switch between Monthly and Yearly statistics"));
        displayModeButton.setSelected(getStatisticsMode().equals(StatisticsMode.YEARLY));
        displayModeButton.selectedProperty().addListener(it -> {
            if (displayModeButton.isSelected()) {
                setStatisticsMode(StatisticsMode.YEARLY);
            } else {
                setStatisticsMode(StatisticsMode.MONTHLY);
            }
        });

        statisticsModeProperty().addListener(it -> displayModeButton.setSelected(getStatisticsMode().equals(StatisticsMode.YEARLY)));

        updateDisplayModeIcon();
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new StatisticsPageSkin(this);
    }

    @Override
    public javafx.scene.Node getToolBarControls() {
        return displayModeButton;
    }

    private void updateDisplayModeIcon() {
        FontAwesome icon = FontAwesome.BAR_CHART;
        final FontIcon graphic = new FontIcon(icon);
        graphic.getStyleClass().addAll("button-icon", "display-mode-icon");
        displayModeButton.setGraphic(graphic);
    }

    private final ObjectProperty<StatisticsMode> statisticsMode = new SimpleObjectProperty<>(this, "statisticsMode", StatisticsMode.MONTHLY);

    public final ObjectProperty<StatisticsMode> statisticsModeProperty() {
        return statisticsMode;
    }

    public final StatisticsMode getStatisticsMode() {
        return statisticsMode.get();
    }

    public final void setStatisticsMode(StatisticsMode mode) {
        this.statisticsMode.set(mode);
    }

    @Override
    public final void goForward() {
        if (getStatisticsMode() == StatisticsMode.MONTHLY) {
            setDate(getDate().plusMonths(1));
        } else {
            setDate(getDate().plusYears(1));
        }
    }

    @Override
    public final void goBack() {
        if (getStatisticsMode() == StatisticsMode.MONTHLY) {
            setDate(getDate().minusMonths(1));
        } else {
            setDate(getDate().minusYears(1));
        }
    }

    @Override
    public final ViewType getPrintViewType() {
        return ViewType.MONTH_VIEW;
    }
}
