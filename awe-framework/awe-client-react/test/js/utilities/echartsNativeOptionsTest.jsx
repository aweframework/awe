import {buildEChartsOption} from "../../../src/utilities/echartsOption";

const day = (index) => new Date(2024, 0, index).getTime();
const rows = Array.from({length: 5}, (_, index) => ({x: day(index + 1), y: 30 + index, y2: 50 + index}));
const build = (model) => buildEChartsOption(JSON.parse(JSON.stringify(model)), rows,
  {t: (text) => text, locale: {}, width: 800, height: 400});
const serieOf = (type, extra = {}, hints = {}) => ({
  id: extra.id ?? type, name: type, type, ...extra, awe: {type, xValue: "x", yValue: "y", ...hints}
});
const timeChart = (series) => ({
  xAxis: [{type: "time", awe: {axis: "x"}}], yAxis: [{type: "value", awe: {axis: "y"}}], series
});

describe('awe-react-client/test/js/utilities/echartsNativeOptionsTest.jsx', () => {

  it('should keep the bar layout options of the model', () => {
    const option = build(timeChart([
      serieOf("bar", {id: "target", itemStyle: {color: "#BBBBBB"}, barMaxWidth: 40, barMinHeight: 3}, {type: "column", yValue: "y2"}),
      serieOf("bar", {id: "actual", barGap: "-100%", barMaxWidth: 20, barMinHeight: 3, barWidth: 16, barCategoryGap: "10%",
        itemStyle: {borderWidth: 0}}, {type: "column"})
    ]));

    const [target, actual] = option.series;
    expect(target).toMatchObject({barMaxWidth: 40, barMinHeight: 3, itemStyle: {color: "#BBBBBB"}});
    expect(actual).toMatchObject({barGap: "-100%", barMaxWidth: 20, barMinHeight: 3, barWidth: 16, barCategoryGap: "10%"});
  });

  it('should keep the label position and offset of the model in every bar', () => {
    const option = build(timeChart([serieOf("bar", {
      label: {show: true, position: "insideTop", offset: [2, -3]}, labelLayout: {hideOverlap: false}
    }, {type: "column"})]));

    const [serie] = option.series;
    expect(serie.label).toMatchObject({show: true, position: "insideTop", offset: [2, -3]});
    expect(serie.labelLayout).toEqual({hideOverlap: false});
    expect(serie.data.map(point => point.label?.position ?? serie.label.position)).toEqual(rows.map(() => "insideTop"));
  });

  it('should fill an area with the opacity of the model instead of the gradient', () => {
    const option = build(timeChart([serieOf("line", {areaStyle: {opacity: 0.3}}, {type: "area"})]));

    expect(option.series[0].areaStyle).toEqual({opacity: 0.3});
  });
});
