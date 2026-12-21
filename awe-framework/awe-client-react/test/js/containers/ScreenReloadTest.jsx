import React from "react";
import {act, cleanup} from "@testing-library/react";
import {MemoryRouter, Route, Routes, useNavigate} from "react-router";
import {DEFAULT_SETTINGS} from "../../../src/redux/actions/settings";
import {renderWithProviders} from "../test-utils";
import {loadScreen} from "../../../src/redux/thunks/screen";
import ViewContainer from "../../../src/containers/ViewContainer";
import SubViewContainer from "../../../src/containers/SubViewContainer";

jest.mock("../../../src/hooks/useViewRegistry", () => ({
  useView: () => ({loading: false, title: "Title", structure: {}})
}));

// The base screen holds the sub screen where its structure places the sub view
jest.mock("../../../src/templates", () => {
  const {createElement} = require("react");
  const {Outlet} = require("react-router");
  return {__esModule: true, default: () => createElement(Outlet)};
});

jest.mock("../../../src/redux/thunks/screen", () => ({
  loadScreen: jest.fn(() => () => Promise.resolve())
}));

let navigate;
const Navigator = () => {
  navigate = useNavigate();
  return null;
};

const loadedViews = () => loadScreen.mock.calls.map(([view]) => view);

async function renderAt(path) {
  await act(async () => renderWithProviders(
    <MemoryRouter initialEntries={[path]}>
      <Navigator/>
      <Routes>
        <Route path="/:screenId" element={<ViewContainer/>}>
          <Route path=":subScreenId" element={<SubViewContainer/>}/>
        </Route>
      </Routes>
    </MemoryRouter>,
    {preloadedState: {settings: DEFAULT_SETTINGS}}
  ));
  loadScreen.mockClear();
}

async function reload(path) {
  await act(async () => navigate(path, {state: {screenReloadToken: Date.now()}}));
}

describe("awe-react-client/test/js/containers/ScreenReloadTest.jsx", () => {
  afterEach(cleanup);

  it("reloads only the sub screen of a screen that has one (#1068)", async () => {
    await renderAt("/base/report");

    await reload("/base/report");

    expect(loadedViews()).toEqual(["report"]);
  });

  it("reloads a screen without a sub screen", async () => {
    await renderAt("/screen");

    await reload("/screen");

    expect(loadedViews()).toEqual(["base"]);
  });
});
